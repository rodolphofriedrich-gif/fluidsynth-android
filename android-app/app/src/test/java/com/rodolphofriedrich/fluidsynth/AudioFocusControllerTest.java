package com.rodolphofriedrich.fluidsynth;

import android.media.AudioManager;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AudioFocusControllerTest {
    @Test
    public void transientLossPausesAndGainResumesPlayback() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        AudioFocusController controller = new AudioFocusController(output, requester);

        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        assertFalse(output.playing);
        assertTrue(output.pauseCount == 1);

        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertTrue(output.playing);
        assertTrue(output.resumeCount == 1);
    }

    @Test
    public void permanentLossWaitsUntilActivityReturnsBeforeResuming() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        AudioFocusController controller = new AudioFocusController(output, requester);

        assertTrue(controller.requestFocus());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS);
        assertFalse(output.playing);

        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertFalse(output.playing);

        assertTrue(controller.onActivityResumed());
        assertTrue(output.playing);
        assertTrue(output.resumeCount == 1);
    }

    @Test
    public void permanentLossResumesOnGainWhenActivityRemainsForegrounded() {
        FakeOutput output = new FakeOutput();
        AudioFocusController controller = new AudioFocusController(output, new FakeRequester());

        assertTrue(controller.requestFocus());
        assertTrue(controller.onActivityResumed());
        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS);
        assertFalse(output.playing);

        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertTrue(output.playing);
        assertTrue(output.resumeCount == 1);
    }

    @Test
    public void duckingChangesOnlyTemporaryOutputGain() {
        FakeOutput output = new FakeOutput();
        AudioFocusController controller = new AudioFocusController(output, new FakeRequester());

        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK);
        assertTrue(output.ducked);

        controller.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        assertFalse(output.ducked);
    }

    @Test
    public void deniedInitialFocusCanBeRequestedAgainWhenActivityResumes() {
        FakeOutput output = new FakeOutput();
        FakeRequester requester = new FakeRequester();
        requester.nextResult = AudioManager.AUDIOFOCUS_REQUEST_FAILED;
        AudioFocusController controller = new AudioFocusController(output, requester);

        assertFalse(controller.requestFocus());
        requester.nextResult = AudioManager.AUDIOFOCUS_REQUEST_GRANTED;

        assertTrue(controller.onActivityResumed());
        assertTrue(requester.requestCount == 2);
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

        @Override
        public int request(AudioFocusController listener) {
            requestCount++;
            return nextResult;
        }

        @Override
        public void abandon(AudioFocusController listener) {}
    }
}
