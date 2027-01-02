package com.rodolphofriedrich.fluidsynth;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** UI for assigning one MIDI input channel to one or more loaded instrument parts. */
public final class MidiRoutingSheet {
    private static final int BG = Color.rgb(17, 25, 39);
    private static final int CONTROL = Color.rgb(23, 34, 51);
    private static final int BORDER = Color.rgb(36, 50, 71);
    private static final int TEXT = Color.rgb(230, 237, 243);
    private static final int MUTED = Color.rgb(148, 163, 184);
    private static final int ACCENT = Color.rgb(56, 166, 240);
    private static final int LAVENDER = Color.rgb(183, 156, 255);

    private MidiRoutingSheet() {}

    public static void show(Context context, TrackManager tracks,
            InstrumentPartStore parts, MidiRoutingStore routes, Runnable onSaved) {
        if (tracks == null || parts == null || routes == null) return;

        List<InstrumentPart> available = new ArrayList<>();
        for (InstrumentPart part : parts.getAll()) {
            int channel = legacyChannel(part.getId());
            if (part.hasSoundFont() && channel >= 0 && tracks.get(channel).hasSoundFont())
                available.add(part);
        }
        if (available.isEmpty()) {
            Toast.makeText(context, "Carregue pelo menos um instrumento antes de configurar o roteamento.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 18), AppUi.dp(context, 14),
                AppUi.dp(context, 18), AppUi.dp(context, 8));
        root.setBackground(surface(context, BG, BORDER, 18));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(context);
        title.setText("Roteamento multitimbral");
        title.setTextColor(TEXT);
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(title);
        TextView explanation = new TextView(context);
        explanation.setText(context.getString(R.string.midi_routing_explanation));
        explanation.setTextColor(MUTED);
        explanation.setTextSize(12);
        LinearLayout.LayoutParams explanationParams = new LinearLayout.LayoutParams(-1, -2);
        explanationParams.topMargin = AppUi.dp(context, 4);
        header.addView(explanation, explanationParams);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        ScrollView body = new ScrollView(context);
        body.setFillViewport(false);
        body.setClipToPadding(false);
        body.setVerticalScrollBarEnabled(true);
        LinearLayout bodyContent = new LinearLayout(context);
        bodyContent.setOrientation(LinearLayout.VERTICAL);
        bodyContent.setPadding(0, AppUi.dp(context, 12), 0, AppUi.dp(context, 16));

        Spinner inputSelector = new Spinner(context);
        String[] inputLabels = new String[16];
        for (int i = 0; i < 16; i++) inputLabels[i] = "Canal MIDI de entrada " + (i + 1);
        ArrayAdapter<String> inputAdapter = new ArrayAdapter<String>(context,
                android.R.layout.simple_spinner_item, inputLabels) {
            @Override public View getView(int position, View convertView,
                    android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(TEXT);
                view.setTextSize(13);
                view.setGravity(Gravity.CENTER_VERTICAL);
                view.setPadding(AppUi.dp(context, 10), 0, AppUi.dp(context, 8), 0);
                return view;
            }
            @Override public View getDropDownView(int position, View convertView,
                    android.view.ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(TEXT);
                view.setTextSize(13);
                view.setPadding(AppUi.dp(context, 12), AppUi.dp(context, 12),
                        AppUi.dp(context, 12), AppUi.dp(context, 12));
                view.setBackgroundColor(CONTROL);
                return view;
            }
        };
        inputAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        inputSelector.setAdapter(inputAdapter);
        inputSelector.setPopupBackgroundDrawable(surface(context, CONTROL, BORDER, 10));
        inputSelector.setBackground(surface(context, CONTROL, BORDER, 10));
        inputSelector.setPadding(AppUi.dp(context, 10), 0, AppUi.dp(context, 10), 0);
        bodyContent.addView(inputSelector, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 48)));

        Button filtersButton = new Button(context);
        filtersButton.setText(context.getString(R.string.midi_filters_button));
        filtersButton.setAllCaps(false);
        filtersButton.setTextColor(ACCENT);
        filtersButton.setTextSize(12);
        filtersButton.setBackground(ripple(context, CONTROL, ACCENT));
        LinearLayout.LayoutParams filtersParams = new LinearLayout.LayoutParams(-1, AppUi.dp(context, 46));
        filtersParams.topMargin = AppUi.dp(context, 8);
        bodyContent.addView(filtersButton, filtersParams);
        filtersButton.setOnClickListener(v ->
                MidiPartSettingsSheet.show(context, parts, available, onSaved));

        TextView section = AppUi.sectionLabel(context, "INSTRUMENTOS DE DESTINO");
        section.setTextColor(LAVENDER);
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(-1, AppUi.dp(context, 34));
        sectionParams.topMargin = AppUi.dp(context, 8);
        bodyContent.addView(section, sectionParams);

        LinearLayout choices = new LinearLayout(context);
        choices.setOrientation(LinearLayout.VERTICAL);
        CheckBox[] checks = new CheckBox[available.size()];
        for (int i = 0; i < available.size(); i++) {
            InstrumentPart part = available.get(i);
            int channel = legacyChannel(part.getId());
            Track track = tracks.get(channel);
            LinearLayout item = new LinearLayout(context);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setOrientation(LinearLayout.HORIZONTAL);
            CheckBox check = new CheckBox(context);
            String name = track.getPresetName() == null ? part.getName() : track.getPresetName();
            check.setText(name + (track.isEnabled() ? "" : "  (inativo)"));
            check.setTextColor(TEXT);
            check.setTextSize(13);
            check.setButtonTintList(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{ACCENT, Color.rgb(75, 91, 112)}));
            check.setMinHeight(AppUi.dp(context, 50));
            check.setGravity(Gravity.CENTER_VERTICAL);
            TextView channelBadge = new TextView(context);
            channelBadge.setText("CH " + (channel + 1));
            channelBadge.setTextColor(ACCENT);
            channelBadge.setTextSize(11);
            channelBadge.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            channelBadge.setGravity(Gravity.CENTER);
            channelBadge.setBackground(surface(context, CONTROL, BORDER, 7));
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                    AppUi.dp(context, 48), AppUi.dp(context, 28));
            badgeParams.rightMargin = AppUi.dp(context, 10);
            item.addView(channelBadge, badgeParams);
            item.addView(check, new LinearLayout.LayoutParams(0, -2, 1f));
            checks[i] = check;
            choices.addView(item, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 50)));
            if (i < available.size() - 1) {
                View divider = new View(context);
                divider.setBackgroundColor(Color.rgb(31, 42, 60));
                choices.addView(divider, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 1)));
            }
        }
        bodyContent.addView(choices);
        body.addView(bodyContent, new ScrollView.LayoutParams(-1, -2));
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));

        View footerDivider = new View(context);
        footerDivider.setBackgroundColor(BORDER);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, AppUi.dp(context, 1));
        dividerParams.topMargin = AppUi.dp(context, 6);
        root.addView(footerDivider, dividerParams);

        LinearLayout footer = new LinearLayout(context);
        footer.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel = new Button(context);
        cancel.setText("Cancelar");
        cancel.setAllCaps(false);
        cancel.setTextColor(Color.rgb(203, 213, 225));
        cancel.setBackground(ripple(context, BG, BORDER));
        Button save = new Button(context);
        save.setText("Salvar");
        save.setAllCaps(false);
        save.setTextColor(Color.WHITE);
        save.setBackground(ripple(context, ACCENT, ACCENT));
        footer.addView(cancel, new LinearLayout.LayoutParams(
                AppUi.dp(context, 104), AppUi.dp(context, 44)));
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                AppUi.dp(context, 104), AppUi.dp(context, 44));
        saveParams.leftMargin = AppUi.dp(context, 8);
        footer.addView(save, saveParams);
        root.addView(footer, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 54)));

        Dialog dialog = new Dialog(context);
        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);

        Runnable refresh = () -> {
            int input = inputSelector.getSelectedItemPosition();
            List<String> selected = routes.getPartIdsForInput(input);
            for (int i = 0; i < available.size(); i++)
                checks[i].setChecked(selected.contains(available.get(i).getId()));
        };
        inputSelector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent,
                    View view, int position, long id) { refresh.run(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        cancel.setOnClickListener(v -> dialog.dismiss());
        save.setOnClickListener(v -> {
            int input = inputSelector.getSelectedItemPosition();
            List<String> selected = new ArrayList<>();
            for (int i = 0; i < available.size(); i++)
                if (checks[i].isChecked()) selected.add(available.get(i).getId());
            if (!routes.setRoute(input, selected)) {
                Toast.makeText(context, "Não foi possível salvar o roteamento MIDI.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (!syncPartAssignments(available, parts, routes)) {
                Toast.makeText(context,
                        "Roteamento salvo, mas não foi possível atualizar os dados de compatibilidade.",
                        Toast.LENGTH_LONG).show();
            }
            if (onSaved != null) onSaved.run();
            Toast.makeText(context, "Roteamento do canal " + (input + 1) + " salvo.",
                    Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.setOnShowListener(ignored -> {
            refresh.run();
            Window window = dialog.getWindow();
            if (window == null) return;
            window.setBackgroundDrawableResource(android.R.color.transparent);
            Configuration config = context.getResources().getConfiguration();
            int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
            int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
            boolean landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE;
            int maxWidth = AppUi.dp(context, landscape ? 560 : 520);
            int width = Math.min(screenWidth - AppUi.dp(context, 24), maxWidth);
            int height = landscape
                    ? screenHeight - AppUi.dp(context, 24)
                    : Math.round(screenHeight * .85f);
            window.setLayout(width, Math.min(height, screenHeight - AppUi.dp(context, 24)));
            window.setGravity(Gravity.CENTER);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = .62f;
            window.setAttributes(params);
        });
        dialog.show();
        refresh.run();
    }

    private static android.graphics.drawable.Drawable surface(Context context,
            int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(AppUi.dp(context, radiusDp));
        drawable.setStroke(AppUi.dp(context, 1), stroke);
        return drawable;
    }

    private static android.graphics.drawable.Drawable ripple(Context context,
            int fill, int stroke) {
        return AppUi.ripple(context, fill, 10, stroke);
    }

    private static boolean syncPartAssignments(List<InstrumentPart> available,
                                                InstrumentPartStore parts,
                                                MidiRoutingStore routes) {
        boolean success = true;
        for (InstrumentPart part : available) {
            List<Integer> assignedInputs = new ArrayList<>();
            for (int input = 0; input < 16; input++) {
                if (routes.getPartIdsForInput(input).contains(part.getId()))
                    assignedInputs.add(input);
            }
            if (!parts.save(part.withInputChannels(assignedInputs))) success = false;
        }
        return success;
    }

    private static int legacyChannel(String id) {
        if (id == null || !id.startsWith("legacy-channel-")) return -1;
        try {
            int channel = Integer.parseInt(id.substring("legacy-channel-".length()));
            return channel >= 0 && channel < 16 ? channel : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}
