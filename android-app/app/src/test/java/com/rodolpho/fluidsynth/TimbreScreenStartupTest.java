package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.res.Configuration;
import android.view.ViewGroup;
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

    @Test
    public void landscapePlacesLfoBesideTuningAndFilterAndAdsrLast() {
        Context context = RuntimeEnvironment.getApplication();
        GridLayout grid = new GridLayout(context);
        View[] modules = {new View(context), new View(context),
                new View(context), new View(context)};
        TimbreModuleGridController controller =
                new TimbreModuleGridController(context, grid, modules);
        Configuration configuration = new Configuration();
        configuration.orientation = Configuration.ORIENTATION_LANDSCAPE;

        controller.update(configuration);

        assertEquals(4, grid.getChildCount());
        assertEquals(modules[0], grid.getChildAt(0));
        assertEquals(modules[1], grid.getChildAt(1));
        assertEquals(modules[3], grid.getChildAt(2));
        assertEquals(modules[2], grid.getChildAt(3));
        GridLayout.LayoutParams adsr = (GridLayout.LayoutParams) modules[2].getLayoutParams();
        assertEquals(3, adsr.columnSpec.getSpanSize());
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
