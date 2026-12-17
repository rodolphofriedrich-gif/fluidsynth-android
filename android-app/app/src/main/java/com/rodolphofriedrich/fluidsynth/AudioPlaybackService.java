package com.rodolphofriedrich.fluidsynth;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Owns the long-lived audio session independently from Activity instances. */
public final class AudioPlaybackService extends Service implements AudioEngine.Listener {
    public interface Listener {
        void onAudioOutputActive();
        void onAudioError(String message);
        void onAudioUnderruns(int totalUnderruns);
    }

    private static final String CHANNEL_ID = "fluidsynth_audio_playback";
    private static final int NOTIFICATION_ID = 4101;
    private static final String ACTION_STOP = "com.rodolphofriedrich.fluidsynth.action.STOP_AUDIO";
    private final NativeBridge nativeBridge = new NativeBridge();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LocalBinder binder = new LocalBinder();
    private final NativeEngineLifecycle.Bridge nativeEngineBridge = new NativeEngineLifecycle.Bridge() {
        @Override public boolean initialize() { return nativeBridge.nativeInit(); }
        @Override public void shutdown() { nativeBridge.nativeShutdown(); }
    };

    private AudioEngine audioEngine;
    private AudioFocusController audioFocusController;
    private Listener listener;
    private boolean nativeLeaseAcquired;

    public final class LocalBinder extends Binder implements MasterVolumeController.AudioOutput {
        public void setListener(Listener value) {
            listener = value;
            if (value != null && audioEngine != null && audioEngine.isPlaying()) {
                mainHandler.post(() -> { if (listener == value) value.onAudioOutputActive(); });
            }
        }
        public void clearListener(Listener expected) {
            if (listener == expected) listener = null;
        }
        public void onActivityResumed() { AudioPlaybackService.this.activityResumed(); }
        public void onActivityPaused() { AudioPlaybackService.this.activityPaused(); }
        @Override public void setMasterVolume(float volume) {
            AudioEngine current = audioEngine;
            if (current != null) current.setMasterVolume(volume);
        }
        public boolean isPlaying() { return audioEngine != null && audioEngine.isPlaying(); }
        public void stopPlayback() { AudioPlaybackService.this.stopPlayback(); }
    }

    public static void start(Context context) {
        Intent intent = new Intent(context, AudioPlaybackService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent);
        else context.startService(intent);
    }

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopPlayback();
            return START_NOT_STICKY;
        }
        Notification notification = buildNotification("Reprodução de áudio em segundo plano");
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
        listener = null;
        return false;
    }

    @Override public void onDestroy() {
        listener = null;
        if (audioFocusController != null) {
            audioFocusController.close();
            audioFocusController = null;
        }
        final AudioEngine pendingEngine = audioEngine;
        audioEngine = null;
        if (pendingEngine != null) pendingEngine.stop();
        final boolean releaseLease = nativeLeaseAcquired;
        nativeLeaseAcquired = false;
        Thread cleanup = new Thread(() -> {
            if (pendingEngine != null) pendingEngine.awaitStoppedAndRelease();
            if (releaseLease) NativeEngineLifecycle.release(nativeEngineBridge);
        }, "FluidSynth-Service-Shutdown");
        cleanup.start();
        super.onDestroy();
    }

    private boolean ensureSession() {
        if (nativeLeaseAcquired) return true;
        if (!NativeEngineLifecycle.acquire(nativeEngineBridge)) {
            notifyError("Não foi possível inicializar o motor de áudio.");
            return false;
        }
        nativeLeaseAcquired = true;
        audioEngine = new AudioEngine(nativeBridge, this);
        audioEngine.setMasterVolume(MasterVolumeSettingsStore.load(this) / 100f);
        try {
            audioFocusController = new AudioFocusController(this, audioEngine);
            if (audioFocusController.requestFocus()) startAudioIfFocused();
        } catch (RuntimeException error) {
            notifyError("Não foi possível obter o foco de áudio.");
        }
        return true;
    }

    private void activityResumed() {
        if (audioFocusController != null && audioFocusController.onActivityResumed()) {
            startAudioIfFocused();
        }
    }
    private void activityPaused() {
        if (audioFocusController != null) audioFocusController.onActivityPaused();
    }
    private void startAudioIfFocused() {
        AudioEngine current = audioEngine;
        if (current == null || current.isPlaying()) return;
        current.start();
        if (current.isPlaying()) {
            updateNotification("Reprodução de áudio em segundo plano");
            mainHandler.post(() -> {
                Listener value = listener;
                if (value != null) value.onAudioOutputActive();
            });
        }
    }
    private void stopPlayback() {
        if (audioFocusController != null) {
            audioFocusController.close();
            audioFocusController = null;
        }
        if (audioEngine != null) audioEngine.stop();
        stopForeground(true);
        stopSelf();
    }

    private void notifyError(String message) {
        mainHandler.post(() -> {
            updateNotification(message);
            Listener value = listener;
            if (value != null) value.onAudioError(message);
        });
    }
    @Override public void onAudioError(String message) { notifyError(message); }
    @Override public void onAudioUnderruns(int totalUnderruns) {
        mainHandler.post(() -> {
            Listener value = listener;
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
    private void updateNotification(String message) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(NOTIFICATION_ID, buildNotification(message));
    }
    private Notification buildNotification(String message) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, openIntent, flags);
        Intent stopIntent = new Intent(this, AudioPlaybackService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(this, 1, stopIntent, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(message)
                .setCategory(Notification.CATEGORY_TRANSPORT)
                .setContentIntent(contentIntent)
                .addAction(android.R.drawable.ic_media_pause, "Parar", stopPendingIntent)
                .setOngoing(true).setShowWhen(false).build();
    }
}
