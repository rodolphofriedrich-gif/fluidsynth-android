package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Coordinates SoundFont library presentation and instrument/preset selection. */
public final class SoundFontWorkflowController {
    public interface Listener {
        void onStatus(String message);
        void onTrackUpdated();
    }

    private final Activity activity;
    private final NativeBridge nativeBridge;
    private final ExecutorService loader;
    private final SoundFontManager soundFontManager;
    private final SoundFontLibraryStore soundFontLibraryStore;
    private final TrackManager trackManager;
    private final LinearLayout libraryListContainer;
    private final Listener listener;

    public SoundFontWorkflowController(Activity activity, NativeBridge nativeBridge,
            ExecutorService loader, SoundFontManager soundFontManager,
            SoundFontLibraryStore soundFontLibraryStore, TrackManager trackManager,
            LinearLayout libraryListContainer, Listener listener) {
        this.activity = activity;
        this.nativeBridge = nativeBridge;
        this.loader = loader;
        this.soundFontManager = soundFontManager;
        this.soundFontLibraryStore = soundFontLibraryStore;
        this.trackManager = trackManager;
        this.libraryListContainer = libraryListContainer;
        this.listener = listener;
    }

    public void refreshLibraryList() {
        if (libraryListContainer == null || soundFontLibraryStore == null) return;
        libraryListContainer.removeAllViews();
        List<File> libraries = soundFontLibraryStore.getLibraries();
        if (libraries.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(activity.getString(R.string.libraries_empty));
            empty.setTextColor(AppUi.MUTED);
            empty.setTextSize(13);
            empty.setPadding(0, AppUi.dp(activity, 8), 0, AppUi.dp(activity, 8));
            libraryListContainer.addView(empty);
            return;
        }
        for (int i = 0; i < libraries.size(); i++) {
            File library = libraries.get(i);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, AppUi.dp(activity, 6), 0, AppUi.dp(activity, 6));
            TextView name = new TextView(activity);
            name.setText(soundFontManager.getDisplayName(library));
            name.setTextColor(AppUi.TEXT);
            name.setTextSize(14);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Switch enabledSwitch = new Switch(activity);
            boolean enabled = soundFontLibraryStore.isEnabled(library);
            enabledSwitch.setText(activity.getString(R.string.library_active));
            AppUi.tint(enabledSwitch);
            enabledSwitch.setContentDescription(activity.getString(
                    R.string.library_toggle_accessibility, soundFontManager.getDisplayName(library)));
            enabledSwitch.setTextColor(enabled ? AppUi.TEXT : AppUi.MUTED);
            enabledSwitch.setChecked(enabled);
            enabledSwitch.setOnCheckedChangeListener((button, checked) -> {
                soundFontLibraryStore.setEnabled(library, checked);
                button.setText(activity.getString(R.string.library_active));
                button.setTextColor(AppUi.TEXT);
                listener.onStatus(activity.getString(
                        checked ? R.string.library_enabled : R.string.library_disabled));
            });
            enabledSwitch.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            LinearLayout.LayoutParams enabledParams = new LinearLayout.LayoutParams(
                    AppUi.dp(activity, 112), AppUi.dp(activity, 40));
            enabledParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
            row.addView(enabledSwitch, enabledParams);

            Button deleteButton = new Button(activity);
            deleteButton.setText(R.string.library_delete);
            deleteButton.setTextSize(10);
            deleteButton.setAllCaps(false);
            deleteButton.setTextColor(VisualTheme.MUTE);
            deleteButton.setPadding(AppUi.dp(activity, 6), 0, AppUi.dp(activity, 6), 0);
            deleteButton.setBackground(AppUi.ripple(activity, Color.TRANSPARENT, 8, 0));
            deleteButton.setContentDescription(activity.getString(
                    R.string.library_delete_accessibility, soundFontManager.getDisplayName(library)));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    AppUi.dp(activity, 64), AppUi.dp(activity, 38));
            row.addView(deleteButton, deleteParams);
            deleteButton.setOnClickListener(v -> new android.app.AlertDialog.Builder(activity,
                    android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(R.string.library_delete_title)
                    .setMessage(activity.getString(R.string.library_delete_confirm,
                            soundFontManager.getDisplayName(library)))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.library_delete, (dialog, which) -> {
                        if (soundFontLibraryStore.isLibraryInUse(library, trackManager)) {
                            listener.onStatus(activity.getString(R.string.library_in_use));
                        } else if (soundFontLibraryStore.deleteLibrary(library, trackManager)) {
                            listener.onStatus(activity.getString(R.string.library_deleted));
                        } else {
                            listener.onStatus(activity.getString(R.string.library_delete_failed));
                        }
                        refreshLibraryList();
                    }).show());
            libraryListContainer.addView(row);
            if (i < libraries.size() - 1) {
                View divider = new View(activity);
                divider.setBackgroundColor(VisualTheme.BORDER);
                libraryListContainer.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(activity, 1)));
            }
        }
    }

    public void showLibraryPicker(int channel) {
        if (soundFontLibraryStore == null) return;
        List<File> availableLibraries = new ArrayList<>();
        for (File library : soundFontLibraryStore.getLibraries()) {
            if (soundFontLibraryStore.isEnabled(library)) availableLibraries.add(library);
        }
        File[] files = availableLibraries.toArray(new File[0]);
        String[] names = new String[files.length];
        for (int i = 0; i < files.length; i++) names[i] = soundFontManager.getDisplayName(files[i]);
        Track selected = trackManager == null ? null : trackManager.get(channel);
        String subtitle = selected == null || !selected.hasSoundFont()
                ? activity.getString(R.string.track_empty_state)
                : selected.getPresetName() == null ? selected.getSoundFontName()
                : selected.getPresetName() + " — " + selected.getSoundFontName();
        ChannelInstrumentSheet.show(activity, channel, subtitle, names,
                new ChannelInstrumentSheet.Listener() {
                    @Override public void onLibrarySelected(int index) {
                        if (index >= 0 && index < files.length) showPresetPicker(channel, files[index]);
                    }
                });
    }

    private void showPresetPicker(int channel, File library) {
        listener.onStatus(activity.getString(R.string.reading_instruments));
        loader.execute(() -> {
            String[] presets;
            synchronized (SoundFontOperationLock.LOCK) {
                presets = library.isFile()
                        ? nativeBridge.nativeListPresets(library.getAbsolutePath()) : null;
            }
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (presets == null || presets.length == 0) {
                    listener.onStatus(activity.getString(R.string.no_presets));
                    return;
                }
                String[] labels = new String[presets.length];
                for (int i = 0; i < presets.length; i++) {
                    String[] fields = presets[i].split("\\|", 3);
                    labels[i] = fields.length == 3
                            ? activity.getString(R.string.preset_bank_program, fields[2], fields[0], fields[1])
                            : presets[i];
                }
                ChannelInstrumentSheet.showPresets(activity, channel,
                        soundFontManager.getDisplayName(library), labels,
                        () -> showLibraryPicker(channel), which -> {
                    if (which < 0 || which >= presets.length) return;
                    try {
                        String[] fields = presets[which].split("\\|", 3);
                        int bank = Integer.parseInt(fields[0]);
                        int program = Integer.parseInt(fields[1]);
                        String presetName = fields[2];
                        loader.execute(() -> {
                            boolean loaded = trackManager.loadSoundFont(channel,
                                    library.getAbsolutePath(), soundFontManager.getDisplayName(library));
                            boolean selectedPreset = loaded
                                    && nativeBridge.nativeSelectTrackPreset(channel, bank, program);
                            activity.runOnUiThread(() -> {
                                if (activity.isFinishing() || activity.isDestroyed()) return;
                                if (selectedPreset) {
                                    trackManager.updatePreset(channel, bank, program, presetName);
                                    listener.onStatus(activity.getString(R.string.preset_selected, presetName));
                                    listener.onTrackUpdated();
                                } else {
                                    listener.onStatus(activity.getString(R.string.preset_load_failed));
                                }
                            });
                        });
                    } catch (Exception error) {
                        listener.onStatus(activity.getString(
                                R.string.preset_select_error, error.getMessage()));
                    }
                });
            });
        });
    }
}
