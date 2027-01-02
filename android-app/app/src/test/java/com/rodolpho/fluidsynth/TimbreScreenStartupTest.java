package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.view.View;
import android.widget.GridLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class TimbreScreenStartupTest {
    @Test
    public void createsAllFourTimbreModulesWithoutIndexError() {
        Context context = RuntimeEnvironment.getApplication();

        TimbreScreen screen = new TimbreScreen(context);

        assertNotNull(screen.scrollView);
        View content = screen.scrollView.getChildAt(0);
        assertNotNull(content);
        GridLayout grid = findModuleGrid(content);
        assertNotNull(grid);
        assertEquals(4, grid.getChildCount());
    }

    private GridLayout findModuleGrid(View view) {
        if (view instanceof GridLayout) return (GridLayout) view;
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                GridLayout found = findModuleGrid(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }
}
