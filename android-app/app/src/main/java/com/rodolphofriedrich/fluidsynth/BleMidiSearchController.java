package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.widget.Switch;
import android.widget.TextView;

/** Coordena o controle visual e as ações da busca BLE MIDI. */
public final class BleMidiSearchController {
    private final Activity activity;
    private final Switch searchSwitch;
    private final TextView statusView;
    private BleMidiInput input;
    private boolean updatingSwitch;

    public BleMidiSearchController(Activity activity, Switch searchSwitch, TextView statusView) {
        if (activity == null || searchSwitch == null || statusView == null) {
            throw new IllegalArgumentException("Activity, seletor e status BLE são obrigatórios");
        }
        this.activity = activity;
        this.searchSwitch = searchSwitch;
        this.statusView = statusView;
    }

    public void bind() {
        searchSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (updatingSwitch) return;
            if (input == null) {
                refresh();
                return;
            }
            input.setScanningEnabled(checked);
            refresh();
        });
    }

    public void setInput(BleMidiInput input) {
        this.input = input;
        refresh();
    }

    public void refresh() {
        boolean enabled = input != null && input.isScanningEnabled();
        updatingSwitch = true;
        try {
            searchSwitch.setChecked(enabled);
            searchSwitch.setContentDescription(activity.getString(enabled
                    ? R.string.ble_search_accessibility_on
                    : R.string.ble_search_accessibility_off));
            searchSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(
                    enabled ? VisualTheme.SUCCESS : AppUi.MUTED));
            searchSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(
                    enabled ? VisualTheme.SUCCESS_SOFT : AppUi.CONTROL_BORDER));
        } finally {
            updatingSwitch = false;
        }
    }

    public void showStatus(String message) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        statusView.setText(activity.getString(R.string.ble_status, message));
        statusView.setTextColor((message.startsWith("Conectado")
                || message.startsWith("Controlador conectado"))
                ? VisualTheme.SUCCESS : AppUi.MUTED);
        refresh();
    }

    public void onPermissionResult(int requestCode, int[] grantResults) {
        BleMidiInput current = input;
        if (current == null || !current.handlesPermissionRequest(requestCode)) return;
        boolean granted = grantResults != null && grantResults.length > 0;
        if (grantResults != null) {
            for (int result : grantResults) {
                granted &= result == PackageManager.PERMISSION_GRANTED;
            }
        }
        current.onPermissionResult(granted);
        refresh();
    }

    public void detach() {
        searchSwitch.setOnCheckedChangeListener(null);
        input = null;
    }
}
