package com.rodolphofriedrich.fluidsynth;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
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
        root.setPadding(AppUi.dp(context, 20), AppUi.dp(context, 12),
                AppUi.dp(context, 20), AppUi.dp(context, 8));

        TextView explanation = new TextView(context);
        explanation.setText("Escolha um canal MIDI de entrada e marque todos os instrumentos que deverão tocar quando ele receber notas.");
        explanation.setTextColor(AppUi.MUTED);
        explanation.setTextSize(13);
        root.addView(explanation);

        Spinner inputSelector = new Spinner(context);
        String[] inputLabels = new String[16];
        for (int i = 0; i < 16; i++) inputLabels[i] = "Canal MIDI de entrada " + (i + 1);
        inputSelector.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, inputLabels));
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context, 48));
        spinnerParams.topMargin = AppUi.dp(context, 8);
        root.addView(inputSelector, spinnerParams);

        TextView section = AppUi.sectionLabel(context, "INSTRUMENTOS DE DESTINO");
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context, 32));
        root.addView(section, sectionParams);

        LinearLayout choices = new LinearLayout(context);
        choices.setOrientation(LinearLayout.VERTICAL);
        CheckBox[] checks = new CheckBox[available.size()];
        for (int i = 0; i < available.size(); i++) {
            InstrumentPart part = available.get(i);
            int channel = legacyChannel(part.getId());
            Track track = tracks.get(channel);
            String label = "CH " + (channel + 1) + "  ·  "
                    + (track.getPresetName() == null ? part.getName() : track.getPresetName());
            if (!track.isEnabled()) label += "  (inativo)";
            CheckBox check = new CheckBox(context);
            check.setText(label);
            check.setTextColor(AppUi.TEXT);
            check.setTextSize(13);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(AppUi.ACCENT));
            check.setMinHeight(AppUi.dp(context, 44));
            checks[i] = check;
            choices.addView(check);
        }

        Button filtersButton = new Button(context);
        filtersButton.setText("Filtros MIDI por instrumento");
        filtersButton.setAllCaps(false);
        filtersButton.setTextColor(AppUi.ACCENT);
        filtersButton.setOnClickListener(v ->
                MidiPartSettingsSheet.show(context, parts, available, onSaved));
        root.addView(filtersButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context, 44)));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        scroll.addView(choices);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context,
                        Math.min(360, Math.max(160, available.size() * 48)))));

        AlertDialog dialog = new AlertDialog.Builder(context,
                android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Roteamento multitimbral")
                .setView(root)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Salvar", null)
                .create();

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

        dialog.setOnShowListener(ignored -> {
            refresh.run();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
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
        });
        dialog.show();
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
