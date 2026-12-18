package com.rodolphofriedrich.fluidsynth;

import android.media.AudioManager;
import org.junit.Test;
import static org.junit.Assert.*;

public class AudioFocusControllerTest {
    @Test public void transientLossPausesAndGainResumesPlayback() {
        FakeOutput output = new FakeOutput();
        AudioFocusController controller = new AudioFocusController(output, new FakeRequester());
        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        assertFalse(output.playing);
        assertEquals(1, output.pauseCount);
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertTrue(output.playing);
        assertEquals(1, output.resumeCount);
    }


    @Test public void activityResumeMustReacquireFocusAfterTransientLoss() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        AudioFocusController controller = new AudioFocusController(output, requester);
        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        requester.nextResult = AudioManager.AUDIOFOCUS_REQUEST_FAILED;

        assertFalse(controller.onActivityResumed());
        assertFalse(output.playing);
        assertEquals(0, output.resumeCount);
        assertEquals(2, requester.requestCount);
    }

    @Test public void activityResumeCanResumeAfterAndroidGrantsFocusAgain() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        AudioFocusController controller = new AudioFocusController(output, requester);
        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);

        assertTrue(controller.onActivityResumed());
        assertTrue(output.playing);
        assertEquals(1, output.resumeCount);
        assertEquals(2, requester.requestCount);
    }

    @Test public void permanentLossDoesNotResumeWhenActivityReturns() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        AudioFocusController controller = new AudioFocusController(output, requester);
        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS);
        assertFalse(output.playing);
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertFalse(output.playing);
        assertTrue(controller.onActivityResumed());
        assertFalse(output.playing);
        assertEquals(0, output.resumeCount);
    }

    @Test public void permanentLossDoesNotResumeOnGainWhileActivityIsForegrounded() {
        FakeOutput output = new FakeOutput();
        AudioFocusController controller = new AudioFocusController(output, new FakeRequester());
        assertTrue(controller.requestFocus());
        assertTrue(controller.onActivityResumed());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS);
        assertFalse(output.playing);
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertFalse(output.playing);
        assertEquals(0, output.resumeCount);
    }

    @Test public void focusListenerCanPreventResumeAfterAnExplicitUserPause() {
        FakeOutput output = new FakeOutput();
        AudioFocusController.FocusListener listener = new AudioFocusController.FocusListener() {
            @Override public void onFocusLost() {}
            @Override public boolean onFocusRegained() { return false; }
        };
        AudioFocusController controller = new AudioFocusController(
                output, new FakeRequester(), listener);
        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertFalse(output.playing);
        assertEquals(0, output.resumeCount);
    }


    @Test public void closeAbandonsFocusRequestEvenAfterTransientLoss() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        AudioFocusController controller = new AudioFocusController(output, requester);
        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        controller.close();
        assertEquals(1, requester.abandonCount);
    }

    @Test public void duckingChangesOnlyTemporaryOutputGain() {
        FakeOutput output = new FakeOutput();
        AudioFocusController controller = new AudioFocusController(output, new FakeRequester());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK);
        assertTrue(output.ducked);
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertFalse(output.ducked);
    }

    @Test public void deniedInitialFocusCanBeRequestedAgainWhenActivityResumes() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        requester.nextResult = AudioManager.AUDIOFOCUS_REQUEST_FAILED;
        AudioFocusController controller = new AudioFocusController(output, requester);
        assertFalse(controller.requestFocus());
        requester.nextResult = AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        assertTrue(controller.onActivityResumed());
        assertEquals(2, requester.requestCount);
    }

    private static final class FakeOutput implements AudioFocusController.AudioOutput {
        boolean playing = true;
        boolean ducked;
        int pauseCount;
        int resumeCount;
        @Override public boolean isPlaying() { return playing; }
        @Override public void pause() { pauseCount++; playing = false; }
        @Override public void resume() { resumeCount++; playing = true; }
        @Override public void setDucked(boolean value) { ducked = value; }
    }

    private static final class FakeRequester implements AudioFocusController.FocusRequester {
        int nextResult = AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        int requestCount;
        int abandonCount;
        @Override public int request(AudioFocusController listener) {
            requestCount++;
            return nextResult;
        }
        @Override public void abandon(AudioFocusController listener) { abandonCount++; }
    }
}
