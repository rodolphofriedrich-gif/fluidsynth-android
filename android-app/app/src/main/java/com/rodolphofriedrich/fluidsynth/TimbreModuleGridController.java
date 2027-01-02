package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.widget.GridLayout;

/** Mantém a disposição responsiva dos módulos do editor de timbre. */
public final class TimbreModuleGridController {
    private final Context context;
    private final GridLayout grid;
    private final View[] modules;

    public TimbreModuleGridController(Context context, GridLayout grid, View[] modules) {
        if (context == null || grid == null || modules == null) {
            throw new IllegalArgumentException("Dependências do grid de timbre não podem ser nulas");
        }
        this.context = context;
        this.grid = grid;
        this.modules = modules.clone();
        for (View module : this.modules) {
            if (module == null) {
                throw new IllegalArgumentException("Módulo de timbre não pode ser nulo");
            }
        }
    }

    public void update(Configuration configuration) {
        if (configuration == null) return;

        boolean landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        int columns = landscape ? 3 : 2;
        grid.removeAllViews();
        grid.setColumnCount(columns);
        grid.setRowCount(landscape ? 2 : 2);

        if (landscape) {
            // Linha superior uniforme: Afinação, Filtro e LFO. ADSR ocupa a linha inferior.
            int[] order = {0, 1, 3, 2};
            for (int position = 0; position < order.length; position++) {
                int moduleIndex = order[position];
                GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                        GridLayout.spec(position == 3 ? 1 : 0),
                        GridLayout.spec(position == 3 ? 0 : position, position == 3 ? 3 : 1, 1f));
                params.width = 0;
                params.height = GridLayout.LayoutParams.WRAP_CONTENT;
                params.setMargins(AppUi.dp(context, 4), AppUi.dp(context, 4),
                        AppUi.dp(context, 4), AppUi.dp(context, 4));
                grid.addView(modules[moduleIndex], params);
            }
        } else {
            for (int i = 0; i < modules.length; i++) {
                GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                        GridLayout.spec(i / columns), GridLayout.spec(i % columns, 1f));
                params.width = 0;
                params.height = GridLayout.LayoutParams.WRAP_CONTENT;
                params.setMargins(AppUi.dp(context, 4), AppUi.dp(context, 4),
                        AppUi.dp(context, 4), AppUi.dp(context, 4));
                grid.addView(modules[i], params);
            }
        }
        grid.requestLayout();
    }
}
