package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.media.midi.MidiDeviceInfo;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.Spinner;

import java.util.ArrayList;
import java.util.List;

/** Gerencia a lista e a seleção do dispositivo MIDI USB/virtual de entrada. */
public final class MidiDeviceSelectionController {
    private final Context context;
    private final Spinner selector;
    private final List<MidiDeviceInfo> availableDevices = new ArrayList<>();
    private UsbMidiInput input;
    private boolean updating;

    public MidiDeviceSelectionController(Context context, Spinner selector) {
        if (context == null || selector == null) {
            throw new IllegalArgumentException("Contexto e seletor MIDI são obrigatórios");
        }
        this.context = context;
        this.selector = selector;
    }

    public void bind() {
        selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent,
                    android.view.View view, int position, long id) {
                if (updating || input == null) return;
                int targetId = position == 0 ? -1
                        : (position - 1 < availableDevices.size()
                            ? availableDevices.get(position - 1).getId() : -1);
                if (input.getSelectedDeviceId() != targetId) input.selectDevice(targetId);
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    public void setInput(UsbMidiInput input) {
        this.input = input;
    }

    public void updateDevices(List<MidiDeviceInfo> devices) {
        if (devices == null) return;
        int previousId = input == null ? -1 : input.getSelectedDeviceId();
        availableDevices.clear();
        availableDevices.addAll(devices);

        List<String> labels = new ArrayList<>();
        labels.add("Nenhum controlador");
        for (MidiDeviceInfo info : availableDevices) {
            String name = info.getProperties().getString(MidiDeviceInfo.PROPERTY_NAME);
            if (name == null || name.trim().isEmpty()) {
                name = context.getString(R.string.device_name_fallback, info.getId());
            }
            String type = info.getType() == MidiDeviceInfo.TYPE_USB
                    ? context.getString(R.string.device_usb)
                    : context.getString(R.string.device_internal_virtual);
            labels.add(context.getString(R.string.device_label, type, name));
        }

        updating = true;
        try {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
                    android.R.layout.simple_spinner_dropdown_item, labels);
            selector.setAdapter(adapter);
            int selectedPosition = 0;
            for (int i = 0; i < availableDevices.size(); i++) {
                if (availableDevices.get(i).getId() == previousId) {
                    selectedPosition = i + 1;
                    break;
                }
            }
            selector.setSelection(selectedPosition, false);
        } finally {
            updating = false;
        }
    }
}
