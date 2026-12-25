package com.rodolphofriedrich.fluidsynth;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.lang.ref.WeakReference;

/** Owns the long-lived audio session independently from Activity instances. */
public final class AudioPlaybackService extends Service implements AudioEngine.Listener {
    public interface Listener {
        void onAudioOutputActive();
        void onAudioError(String message);
        void onAudioUnderruns(int totalUnderruns);
    }

    private static volatile AudioPlaybackService currentInstance;
    private MidiBackgroundRuntime midiRuntime;
    private boolean noisyReceiverRegistered;
    private final BroadcastReceiver noisyReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent != null && AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())
                    && playbackState.isPlaying()) {
                // A wired/Bluetooth route disappeared: stop output until the user
                // explicitly resumes, rather than unexpectedly playing on speakers.
                pausePlaybackByUser();
            }
        }
    };

    private static final String CHANNEL_ID = "fluidsynth_audio_playback";
    private static final int NOTIFICATION_ID = 4101;
    private static final String ACTION_STOP = "com.rodolphofriedrich.fluidsynth.action.STOP_AUDIO";
    private static final String ACTION_PLAY = "com.rodolphofriedrich.fluidsynth.action.PLAY_AUDIO";
    private static final String ACTION_PAUSE = "com.rodolphofriedrich.fluidsynth.action.PAUSE_AUDIO";
    private final NativeBridge nativeBridge = new NativeBridge();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LocalBinder binder = new LocalBinder();
    private final PlaybackSessionState playbackState = new PlaybackSessionState();
    private final NativeEngineLifecycle.Bridge nativeEngineBridge = new NativeEngineLifecycle.Bridge() {
        @Override public boolean initialize() { return nativeBridge.nativeInit(); }
        @Override public void shutdown() { nativeBridge.nativeShutdown(); }
    };

    private AudioEngine audioEngine;
    private AudioFocusController audioFocusController;
    private MediaSession mediaSession;
    private WeakReference<Listener> listener = new WeakReference<>(null);
    private NativeEngineLifecycle.Lease audioLease;
    private NativeEngineLifecycle.Lease midiRuntimeLease;
    private boolean sessionCleanupPending;
    private boolean restartAfterCleanup;
    private boolean stopAfterCleanup;
    private boolean activityVisible;

    public final class LocalBinder extends Binder implements MasterVolumeController.AudioOutput {
        public void setListener(Listener value) {
            listener = new WeakReference<>(value);
            if (value != null && playbackState.isPlaying()) {
                mainHandler.post(() -> {
                    if (listener.get() == value) value.onAudioOutputActive();
                });
            }
        }
        public void clearListener(Listener expected) {
            if (listener.get() == expected) listener.clear();
        }
        public void onActivityResumed() { AudioPlaybackService.this.activityResumed(); }
        public void onActivityPaused() { AudioPlaybackService.this.activityPaused(); }
        @Override public void setMasterVolume(float volume) {
            AudioEngine current = audioEngine;
            if (current != null) current.setMasterVolume(volume);
        }
        public boolean isPlaying() { return playbackState.isPlaying(); }
        public String getPlaybackPhase() { return playbackState.getPhase().name(); }
        public void stopPlayback() { AudioPlaybackService.this.stopPlayback(); }
        public void adoptMidiRuntime(MidiBackgroundRuntime runtime) {
            AudioPlaybackService.this.adoptMidiRuntime(runtime);
        }
    }

    static MidiBackgroundRuntime getRetainedMidiRuntime() {
        AudioPlaybackService service = currentInstance;
        return service == null ? null : service.midiRuntime;
    }

    static boolean ownsMidiRuntime(MidiRouter router) {
        MidiBackgroundRuntime runtime = getRetainedMidiRuntime();
        return runtime != null && runtime.midiRouter == router;
    }

    private synchronized void adoptMidiRuntime(MidiBackgroundRuntime runtime) {
        if (runtime == null || midiRuntime != null) return;
        // Keep the native synth alive for as long as this service owns MIDI
        // connections, even when the user stops AudioTrack playback.
        midiRuntimeLease = NativeEngineLifecycle.acquireLease(nativeEngineBridge);
        if (midiRuntimeLease == null) {
            notifyError("Não foi possível manter o motor ativo para as entradas MIDI.");
            return;
        }
        midiRuntime = runtime;
    }

    public static void start(Context context) {
        Intent intent = new Intent(context, AudioPlaybackService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent);
        else context.startService(intent);
    }

    @Override public void onCreate() {
        super.onCreate();
        currentInstance = this;
        createNotificationChannel();
        createMediaSession();
        IntentFilter noisyFilter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(noisyReceiver, noisyFilter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(noisyReceiver, noisyFilter);
        }
        noisyReceiverRegistered = true;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (ACTION_STOP.equals(intent.getAction())) {
                stopPlayback();
                return START_NOT_STICKY;
            }
            if (ACTION_PLAY.equals(intent.getAction())) {
                playPlayback();
                return START_NOT_STICKY;
            }
            if (ACTION_PAUSE.equals(intent.getAction())) {
                pausePlaybackByUser();
                return START_NOT_STICKY;
            }
        }
        // A notification Stop is authoritative for this service instance. Activity
        // lifecycle callbacks must not silently recreate the session.
        if (playbackState.isStopRequested()) {
            // Cancel a pending startForegroundService request while a previous
            // session is still shutting down; otherwise Android may report an FGS timeout.
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        stopAfterCleanup = false;
        Notification notification = buildNotification("Preparando saída de áudio");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        if (!ensureSession()) {
            stopForeground(true);
            stopSelf(startId);
        }
        return START_NOT_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return binder; }
    @Override public boolean onUnbind(Intent intent) {
        listener.clear();
        return false;
    }

    @Override public void onDestroy() {
        listener.clear();
        if (noisyReceiverRegistered) {
            try { unregisterReceiver(noisyReceiver); } catch (IllegalArgumentException ignored) {}
            noisyReceiverRegistered = false;
        }
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
            mediaSession = null;
        }
        MidiBackgroundRuntime runtime = midiRuntime;
        midiRuntime = null;
        if (runtime != null) {
            runtime.midiInputCoordinator.close();
            runtime.midiRouter.close();
        }
        NativeEngineLifecycle.Lease runtimeLease = midiRuntimeLease;
        midiRuntimeLease = null;
        if (runtimeLease != null) runtimeLease.close();
        if (currentInstance == this) currentInstance = null;
        releaseSessionDuringDestroy();
        super.onDestroy();
    }

    private void releaseSessionDuringDestroy() {
        if (audioFocusController != null) {
            audioFocusController.close();
            audioFocusController = null;
        }
        final AudioEngine pendingEngine = audioEngine;
        audioEngine = null;
        if (pendingEngine != null) pendingEngine.stop();
        final NativeEngineLifecycle.Lease pendingLease = audioLease;
        audioLease = null;
        if (pendingEngine == null && pendingLease == null) return;
        Thread cleanup = new Thread(() -> {
            if (pendingEngine != null) pendingEngine.awaitStoppedAndRelease();
            if (pendingLease != null) pendingLease.close();
        }, "FluidSynth-Service-Shutdown");
        cleanup.start();
    }

    private boolean ensureSession() {
        if (playbackState.isStopRequested()) return false;
        if (sessionCleanupPending) {
            restartAfterCleanup = true;
            return true;
        }
        if (audioLease != null) return true;
        final boolean acquired;
        try {
            audioLease = NativeEngineLifecycle.acquireLease(nativeEngineBridge);
            acquired = audioLease != null;
        } catch (RuntimeException error) {
            playbackState.markError();
            notifyError("Não foi possível inicializar o motor de áudio.");
            return false;
        }
        if (!acquired) {
            playbackState.markError();
            notifyError("Não foi possível inicializar o motor de áudio.");
            return false;
        }
        try {
            audioEngine = new AudioEngine(nativeBridge, this);
            audioEngine.setMasterVolume(MasterVolumeSettingsStore.load(this) / 100f);
            audioFocusController = new AudioFocusController(this, audioEngine,
                    new AudioFocusController.FocusListener() {
                @Override public void onFocusLost() {
                    if (playbackState.pauseForFocus()) {
                        updateNotification("Áudio pausado: aguardando foco do sistema");
                    }
                }
                @Override public boolean onFocusRegained() {
                    boolean shouldResume = playbackState.resumeFromFocus();
                    if (shouldResume) {
                        updateNotification("Reprodução de áudio em segundo plano");
                    }
                    return shouldResume;
                }
            });
            if (audioFocusController.requestFocus()) {
                startAudioIfFocused();
            } else if (activityVisible && audioFocusController.onActivityResumed()) {
                startAudioIfFocused();
            } else {
                notifyError("Aguardando disponibilidade do foco de áudio.");
            }
        } catch (RuntimeException error) {
            recoverFromAudioOutputError("Não foi possível obter o foco de áudio.");
        }
        return true;
    }

    private void activityResumed() {
        activityVisible = true;
        if (playbackState.isStopRequested()) return;
        if (sessionCleanupPending || audioLease == null) {
            restartAfterCleanup = sessionCleanupPending;
            start(this);
            return;
        }
        if (audioFocusController != null && audioFocusController.onActivityResumed()) {
            startAudioIfFocused();
        }
    }

    private void activityPaused() {
        activityVisible = false;
        if (audioFocusController != null) audioFocusController.onActivityPaused();
    }

    private void startAudioIfFocused() {
        AudioEngine current = audioEngine;
        if (current == null || !playbackState.beginStart()) return;
        current.start();
        if (current.isPlaying()) {
            playbackState.markStarted();
            if (mediaSession != null) mediaSession.setActive(true);
            updateNotification("Reprodução de áudio em segundo plano");
            mainHandler.post(() -> {
                Listener value = listener.get();
                if (value != null) value.onAudioOutputActive();
            });
        } else if (playbackState.getPhase() == PlaybackSessionState.Phase.STARTING) {
            playbackState.markError();
            notifyError("Não foi possível iniciar a saída de áudio.");
        }
    }

    private void pausePlaybackByUser() {
        if (!playbackState.pauseByUser()) return;
        AudioEngine current = audioEngine;
        if (current != null) current.pause();
        updateNotification("Reprodução pausada");
    }

    private void playPlayback() {
        if (playbackState.isStopRequested()) return;
        if (audioLease == null) {
            ensureSession();
            return;
        }
        if (playbackState.getPhase() == PlaybackSessionState.Phase.PAUSED_FOR_FOCUS) {
            if (audioFocusController == null || !audioFocusController.requestFocus()) {
                updateNotification("Aguardando foco de áudio");
                return;
            }
            AudioEngine current = audioEngine;
            if (current != null && playbackState.resumeFromFocus()) {
                current.resume();
                if (current.isPlaying()) {
                    if (mediaSession != null) mediaSession.setActive(true);
                    updateNotification("Reprodução de áudio em segundo plano");
                } else {
                    playbackState.markError();
                    updateNotification("Falha ao retomar reprodução");
                }
            }
            return;
        }
        if (playbackState.getPhase() == PlaybackSessionState.Phase.PAUSED_BY_USER) {
            if (audioFocusController == null || !audioFocusController.requestFocus()) {
                updateNotification("Aguardando foco de áudio");
                return;
            }
            AudioEngine current = audioEngine;
            if (current != null && playbackState.beginResumeByUser()) {
                current.resume();
                if (current.isPlaying()) {
                    playbackState.markStarted();
                    if (mediaSession != null) mediaSession.setActive(true);
                    updateNotification("Reprodução de áudio em segundo plano");
                } else {
                    playbackState.markError();
                    updateNotification("Falha ao retomar reprodução");
                }
            }
            return;
        }
        if (audioFocusController != null && audioFocusController.requestFocus()) {
            startAudioIfFocused();
        }
    }

    private void stopPlayback() {
        playbackState.requestStop();
        if (sessionCleanupPending) {
            restartAfterCleanup = false;
            stopAfterCleanup = true;
            stopForeground(true);
            return;
        }
        if (audioFocusController != null) {
            audioFocusController.close();
            audioFocusController = null;
        }
        final AudioEngine pendingEngine = audioEngine;
        audioEngine = null;
        if (pendingEngine != null) pendingEngine.stop();
        final NativeEngineLifecycle.Lease pendingLease = audioLease;
        audioLease = null;
        stopForeground(true);
        if (pendingEngine == null && pendingLease == null) {
            playbackState.markStopped();
            if (mediaSession != null) {
                mediaSession.setActive(false);
                syncMediaSessionState();
            }
            stopSelf();
            return;
        }
        sessionCleanupPending = true;
        stopAfterCleanup = true;
        Thread cleanup = new Thread(() -> {
            if (pendingEngine != null) pendingEngine.awaitStoppedAndRelease();
            if (pendingLease != null) pendingLease.close();
            mainHandler.post(() -> {
                sessionCleanupPending = false;
                playbackState.markStopped();
                if (mediaSession != null) {
                    mediaSession.setActive(false);
                    syncMediaSessionState();
                }
                if (restartAfterCleanup && !playbackState.isStopRequested()) {
                    restartAfterCleanup = false;
                    stopAfterCleanup = false;
                    start(AudioPlaybackService.this);
                } else if (stopAfterCleanup) {
                    stopSelf();
                }
            });
        }, "FluidSynth-Stop-Playback");
        cleanup.start();
    }

    private void notifyError(String message) {
        mainHandler.post(() -> {
            updateNotification(message);
            Listener value = listener.get();
            if (value != null) value.onAudioError(message);
        });
    }

    @Override public void onAudioError(String message) {
        mainHandler.post(() -> recoverFromAudioOutputError(message));
    }

    /**
     * A failed render loop cannot keep a foreground notification, focus request,
     * AudioTrack or native-engine lease alive. Cleanup is serialized off the main
     * thread; the bound service remains available for an explicit retry.
     */
    private void recoverFromAudioOutputError(String message) {
        if (playbackState.isStopRequested()
                || playbackState.getPhase() == PlaybackSessionState.Phase.STOPPING
                || sessionCleanupPending) {
            return;
        }
        playbackState.markError();
        notifyError(message);
        if (audioFocusController != null) {
            audioFocusController.close();
            audioFocusController = null;
        }
        final AudioEngine failedEngine = audioEngine;
        audioEngine = null;
        if (failedEngine != null) failedEngine.stop();
        final NativeEngineLifecycle.Lease pendingLease = audioLease;
        audioLease = null;
        if (failedEngine == null && pendingLease == null) {
            stopForeground(true);
            if (mediaSession != null) {
                mediaSession.setActive(false);
                syncMediaSessionState();
            }
            return;
        }
        sessionCleanupPending = true;
        Thread cleanup = new Thread(() -> {
            if (failedEngine != null) failedEngine.awaitStoppedAndRelease();
            if (pendingLease != null) pendingLease.close();
            mainHandler.post(() -> {
                sessionCleanupPending = false;
                playbackState.markError();
                if (restartAfterCleanup && !playbackState.isStopRequested()) {
                    restartAfterCleanup = false;
                    stopAfterCleanup = false;
                    start(AudioPlaybackService.this);
                } else {
                    restartAfterCleanup = false;
                    stopForeground(true);
                    if (mediaSession != null) {
                        mediaSession.setActive(false);
                        syncMediaSessionState();
                    }
                }
            });
        }, "FluidSynth-Output-Recovery");
        cleanup.start();
    }

    @Override public void onAudioUnderruns(int totalUnderruns) {
        mainHandler.post(() -> {
            Listener value = listener.get();
            if (value != null) value.onAudioUnderruns(totalUnderruns);
        });
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                "Reprodução de áudio", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Mantém a reprodução do FluidSynth ativa em segundo plano.");
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    private void createMediaSession() {
        mediaSession = new MediaSession(this, "FluidSynthPlayback");
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent activityIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags);
        mediaSession.setSessionActivity(activityIntent);
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { playPlayback(); }
            @Override public void onPause() { pausePlaybackByUser(); }
            @Override public void onStop() { stopPlayback(); }
        }, mainHandler);
        mediaSession.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, getString(R.string.app_name))
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "FluidSynth")
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "MIDI Player")
                .build());
        // Keep the session inactive until audio actually starts. It is activated
        // by startAudioIfFocused() and deactivated when playback stops or fails.
        mediaSession.setActive(false);
        syncMediaSessionState();
    }

    private void syncMediaSessionState() {
        if (mediaSession == null) return;
        PlaybackSessionState.Phase phase = playbackState.getPhase();
        int state;
        float speed = 0f;
        switch (phase) {
            case PLAYING:
                state = PlaybackState.STATE_PLAYING;
                speed = 1f;
                break;
            case PAUSED_BY_USER:
            case PAUSED_FOR_FOCUS:
                state = PlaybackState.STATE_PAUSED;
                break;
            case STARTING:
                state = PlaybackState.STATE_BUFFERING;
                break;
            case STOPPING:
            case IDLE:
                state = PlaybackState.STATE_STOPPED;
                break;
            case ERROR:
                state = PlaybackState.STATE_ERROR;
                break;
            default:
                state = PlaybackState.STATE_NONE;
                break;
        }
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP;
        mediaSession.setPlaybackState(new PlaybackState.Builder()
                .setActions(actions)
                .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, speed)
                .build());
    }

    private void updateNotification(String message) {
        syncMediaSessionState();
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(NOTIFICATION_ID, buildNotification(message));
    }

    private Notification buildNotification(String message) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, openIntent, flags);
        Intent toggleIntent = new Intent(this, AudioPlaybackService.class);
        boolean playing = playbackState.isPlaying();
        toggleIntent.setAction(playing ? ACTION_PAUSE : ACTION_PLAY);
        PendingIntent togglePendingIntent = PendingIntent.getService(this, 2, toggleIntent, flags);
        Intent stopIntent = new Intent(this, AudioPlaybackService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(this, 1, stopIntent, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(message)
                .setCategory(Notification.CATEGORY_TRANSPORT)
                .setContentIntent(contentIntent)
                .addAction(playing ? android.R.drawable.ic_media_pause
                                : android.R.drawable.ic_media_play,
                        playing ? "Pausar" : "Reproduzir", togglePendingIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Parar", stopPendingIntent)
                .setOngoing(true).setShowWhen(false);
        if (mediaSession != null) {
            builder.setStyle(new Notification.MediaStyle()
                    .setMediaSession(mediaSession.getSessionToken())
                    .setShowActionsInCompactView(0, 1));
        }
        return builder.build();
    }
}
