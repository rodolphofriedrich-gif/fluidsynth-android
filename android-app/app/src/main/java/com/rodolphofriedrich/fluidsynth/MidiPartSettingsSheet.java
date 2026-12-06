package com.rodolphofriedrich.fluidsynth;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Per-instrument MIDI filter editor. Program Change is disabled by default. */
public final class MidiPartSettingsSheet {
    // CC 0/32 are coupled to Program Change; CC 102–117 are reserved by the CS-80 channel gates.
    private static final int[] CONTROLLERS = createControllerList();

    private static int[] createControllerList() {
        int[] values = new int[110];
        int index = 0;
        for (int controller = 0; controller <= 127; controller++) {
            if (controller == 0 || controller == 32
                    || (controller >= 102 && controller <= 117)) continue;
            values[index++] = controller;
        }
        return values;
    }

    private MidiPartSettingsSheet() {}

    public static void show(Context context, InstrumentPartStore store,
                            List<InstrumentPart> available, Runnable onSaved) {
        if (context == null || store == null || available == null || available.isEmpty()) return;
        String[] labels = new String[available.size()];
        for (int i = 0; i < available.size(); i++) {
            InstrumentPart part = available.get(i);
            labels[i] = part.getName() + "  (" + part.getId() + ")";
        }
        new AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Escolher instrumento")
                .setItems(labels, (dialog, which) -> {
                    if (which >= 0 && which < available.size())
                        edit(context, store, available.get(which), onSaved);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static void edit(Context context, InstrumentPartStore store,
                             InstrumentPart original, Runnable onSaved) {
        InstrumentPart current = store.get(original.getId());
        if (current == null) {
            Toast.makeText(context, "Instrumento não encontrado.", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 20), AppUi.dp(context, 12),
                AppUi.dp(context, 20), AppUi.dp(context, 8));

        CheckBox programChange = checkbox(context, "Permitir troca de programa (Program Change / preset)");
        programChange.setChecked(current.acceptsProgramChange());
        root.addView(programChange);

        android.widget.TextView note = new android.widget.TextView(context);
        note.setText("Os controles MIDI (Control Change / CC) abaixo são encaminhados somente para este instrumento. CC 0 e CC 32 (seleção de banco) dependem da opção Program Change. CC 102–117 são reservados pelo editor CS-80.");
        note.setTextColor(AppUi.MUTED);
        note.setTextSize(12);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = AppUi.dp(context, 6);
        noteParams.bottomMargin = AppUi.dp(context, 8);
        root.addView(note, noteParams);

        CheckBox[] controls = new CheckBox[CONTROLLERS.length];
        List<Integer> selected = current.getForwardedControllers();
        LinearLayout controlList = new LinearLayout(context);
        controlList.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < CONTROLLERS.length; i++) {
            int cc = CONTROLLERS[i];
            String description = controllerName(cc);
            CheckBox check = checkbox(context, "CC " + cc + " — " + description);
            check.setChecked(selected.contains(cc));
            controls[i] = check;
            controlList.addView(check);
        }
        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        scroll.setFillViewport(false);
        scroll.addView(controlList);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context, 340)));

        new AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Filtros MIDI — " + current.getName())
                .setView(root)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Salvar", (dialog, which) -> {
                    List<Integer> forwarded = new ArrayList<>();
                    for (int i = 0; i < controls.length; i++)
                        if (controls[i].isChecked()) forwarded.add(CONTROLLERS[i]);
                    if (programChange.isChecked()) {
                        if (!forwarded.contains(0)) forwarded.add(0);
                        if (!forwarded.contains(32)) forwarded.add(32);
                    } else {
                        forwarded.remove(Integer.valueOf(0));
                        forwarded.remove(Integer.valueOf(32));
                    }
                    InstrumentPart updated = current.withMidiFilters(
                            programChange.isChecked(), forwarded);
                    if (!store.save(updated)) {
                        Toast.makeText(context, "Não foi possível salvar os filtros MIDI.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (onSaved != null) onSaved.run();
                    Toast.makeText(context, "Filtros de " + current.getName() + " salvos.",
                            Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static CheckBox checkbox(Context context, String label) {
        CheckBox check = new CheckBox(context);
        check.setText(label);
        check.setTextColor(AppUi.TEXT);
        check.setTextSize(13);
        check.setButtonTintList(android.content.res.ColorStateList.valueOf(AppUi.ACCENT));
        check.setMinHeight(AppUi.dp(context, 42));
        return check;
    }

    private static String controllerName(int cc) {
        switch (cc) {
            case 1: return "Modulação (Modulation)";
            case 7: return "Volume";
            case 10: return "Panorâmica (Pan)";
            case 11: return "Expressão (Expression)";
            case 64: return "Sustentação (Sustain)";
            case 65: return "Portamento";
            case 71: return "Ressonância (Resonance)";
            case 74: return "Corte (Cutoff)";
            case 91: return "Envio de Reverb (Reverb Send)";
            case 93: return "Envio de Chorus (Chorus Send)";
            case 120: return "Silenciar tudo (All Sound Off)";
            case 121: return "Redefinir controles (Reset All Controllers)";
            case 123: return "Desligar todas as notas (All Notes Off)";
            default: return "Controller";
        }
    }
}
