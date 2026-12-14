package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.util.concurrent.ExecutorService;

/** Handles the asynchronous import of selected SoundFont documents. */
public final class SoundFontImportController {
    public interface Listener {
        void onStatus(String message);
        void onLibrariesChanged();
        void onTrackUpdated();
    }

    private static final int IMPORT_LIBRARY_ONLY = -2;
    private final Activity activity;
    private final ExecutorService loader;
    private final SoundFontManager soundFontManager;
    private final TrackManager trackManager;
    private final ProgressBar channelProgressBar;
    private final TextView channelProgressText;
    private final View channelProgressPanel;
    private final ProgressBar libraryProgressBar;
    private final TextView libraryProgressText;
    private final View libraryProgressPanel;
    private final Listener listener;

    public SoundFontImportController(Activity activity, ExecutorService loader,
            SoundFontManager soundFontManager, TrackManager trackManager,
            ProgressBar channelProgressBar, TextView channelProgressText,
            View channelProgressPanel, ProgressBar libraryProgressBar,
            TextView libraryProgressText, View libraryProgressPanel, Listener listener) {
        this.activity = activity;
        this.loader = loader;
        this.soundFontManager = soundFontManager;
        this.trackManager = trackManager;
        this.channelProgressBar = channelProgressBar;
        this.channelProgressText = channelProgressText;
        this.channelProgressPanel = channelProgressPanel;
        this.libraryProgressBar = libraryProgressBar;
        this.libraryProgressText = libraryProgressText;
        this.libraryProgressPanel = libraryProgressPanel;
        this.listener = listener;
    }

    public void importSelectedDocument(Uri uri, int requestedChannel) {
        if (uri == null) return;
        final boolean libraryOnly = requestedChannel == IMPORT_LIBRARY_ONLY;
        final int channel = requestedChannel >= 0 ? requestedChannel
                : (trackManager == null ? 0 : trackManager.getActiveChannel());
        final ProgressBar progressBar = libraryOnly ? libraryProgressBar : channelProgressBar;
        final TextView progressText = libraryOnly ? libraryProgressText : channelProgressText;
        final View progressPanel = libraryOnly ? libraryProgressPanel : channelProgressPanel;
        showProgress(progressBar, progressText, progressPanel);
        if (!libraryOnly) {
            listener.onStatus(activity.getString(R.string.import_channel_started, channel + 1));
        }

        loader.execute(() -> {
            String result;
            try {
                String displayName = getSoundFontDisplayName(uri);
                File importedFile = soundFontManager.importForTrack(uri, channel, displayName,
                        (copiedBytes, totalBytes) -> updateProgress(progressBar, progressText,
                                copiedBytes, totalBytes));
                if (libraryOnly) {
                    result = activity.getString(R.string.library_imported, displayName);
                } else {
                    runOnUiThread(() -> {
                        if (!isActivityUnavailable() && progressText != null && progressBar != null) {
                            progressText.setText(R.string.import_loaded);
                            progressBar.setIndeterminate(true);
                        }
                    });
                    boolean loaded = trackManager != null && trackManager.loadSoundFont(
                            channel, importedFile.getAbsolutePath(), displayName);
                    result = loaded
                            ? activity.getString(R.string.import_channel_success, channel + 1, displayName)
                            : activity.getString(R.string.import_channel_failed);
                }
            } catch (Exception error) {
                result = activity.getString(R.string.import_error, error.getMessage());
            }
            final String message = result;
            runOnUiThread(() -> {
                if (isActivityUnavailable()) return;
                hideProgress(progressBar, progressText, progressPanel);
                listener.onStatus(message);
                listener.onLibrariesChanged();
                if (!libraryOnly) listener.onTrackUpdated();
            });
        });
    }

    private String getSoundFontDisplayName(Uri uri) {
        Cursor cursor = null;
        try {
            cursor = activity.getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String name = cursor.getString(index);
                    if (name != null && !name.trim().isEmpty()) return name;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        String fallback = uri.getLastPathSegment();
        return fallback == null || fallback.trim().isEmpty()
                ? activity.getString(R.string.soundfont_default_filename) : fallback;
    }

    private void showProgress(ProgressBar progressBar, TextView progressText, View progressPanel) {
        if (progressBar == null || progressText == null) return;
        progressBar.setIndeterminate(true);
        progressBar.setProgress(0);
        progressBar.setVisibility(View.VISIBLE);
        progressText.setText(activity.getString(R.string.import_preparing));
        progressText.setVisibility(View.VISIBLE);
        if (progressPanel != null) progressPanel.setVisibility(View.VISIBLE);
    }

    private void updateProgress(ProgressBar progressBar, TextView progressText,
            long copiedBytes, long totalBytes) {
        runOnUiThread(() -> {
            if (isActivityUnavailable() || progressBar == null || progressText == null) return;
            if (totalBytes > 0) {
                int percent = (int) Math.min(100, (copiedBytes * 100.0) / totalBytes);
                progressBar.setIndeterminate(false);
                progressBar.setProgress(percent * 10);
                progressText.setText(activity.getString(R.string.import_copy_progress, percent,
                        android.text.format.Formatter.formatShortFileSize(activity, copiedBytes),
                        android.text.format.Formatter.formatShortFileSize(activity, totalBytes)));
            } else {
                progressBar.setIndeterminate(true);
                progressText.setText(activity.getString(R.string.import_copy_progress_unknown,
                        android.text.format.Formatter.formatShortFileSize(activity, copiedBytes)));
            }
        });
    }

    private void hideProgress(ProgressBar progressBar, TextView progressText, View progressPanel) {
        if (progressBar == null || progressText == null) return;
        progressBar.setIndeterminate(false);
        progressBar.setProgress(0);
        progressBar.setVisibility(View.GONE);
        progressText.setVisibility(View.GONE);
        if (progressPanel != null) progressPanel.setVisibility(View.GONE);
    }

    private void runOnUiThread(Runnable action) {
        activity.runOnUiThread(action);
    }

    private boolean isActivityUnavailable() {
        return activity.isFinishing() || activity.isDestroyed();
    }
}
