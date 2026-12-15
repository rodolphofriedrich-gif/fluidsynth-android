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

        int columns = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ? 2 : 1;
        grid.removeAllViews();
        grid.setColumnCount(columns);
        grid.setRowCount((modules.length + columns - 1) / columns);

        for (int i = 0; i < modules.length; i++) {
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(i / columns), GridLayout.spec(i % columns, 1f));
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(AppUi.dp(context, 4), AppUi.dp(context, 4),
                    AppUi.dp(context, 4), AppUi.dp(context, 4));
            grid.addView(modules[i], params);
        }
        grid.requestLayout();
    }
}
