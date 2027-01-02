package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.view.MotionEvent;
import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class SliderAndLibraryPlacementTest {
    @Test
    public void verticalSliderRespondsWhenDragStartsAwayFromFaderCap() {
        Context context = RuntimeEnvironment.getApplication();
        VerticalSliderView slider = new VerticalSliderView(context);
        int width = Math.round(48f * context.getResources().getDisplayMetrics().density);
        int height = Math.round(104f * context.getResources().getDisplayMetrics().density);
        slider.layout(0, 0, width, height);
        final boolean[] changed = {false};
        slider.setListener((view, value, tracking) -> {
            if (value < 0.5f) changed[0] = true;
        });

        long start = 100L;
        float x = width / 2f;
        slider.dispatchTouchEvent(MotionEvent.obtain(start, start,
                MotionEvent.ACTION_DOWN, x, height * 0.55f, 0));
        slider.dispatchTouchEvent(MotionEvent.obtain(start, start + 80,
                MotionEvent.ACTION_MOVE, x, height * 0.28f, 0));
        slider.dispatchTouchEvent(MotionEvent.obtain(start, start + 120,
                MotionEvent.ACTION_UP, x, height * 0.28f, 0));

        assertTrue("O fader deve responder ao arrasto iniciado no trilho.", changed[0]);
    }

    @Test
    public void settingsScreenAcceptsSoundFontLibraryAction() {
        Context context = RuntimeEnvironment.getApplication();
        SettingsScreen screen = new SettingsScreen(context);
        Button libraryButton = new Button(context);
        screen.addInstrumentButton(libraryButton);

        assertNotNull(libraryButton.getParent());
        assertEquals("SF2 · Biblioteca", libraryButton.getText().toString());
    }
}
