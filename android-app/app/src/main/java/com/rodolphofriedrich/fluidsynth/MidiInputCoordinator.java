package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.media.midi.MidiDeviceInfo;

/** Owns the lifecycle of the USB and BLE MIDI input adapters. */
public final class MidiInputCoordinator implements AutoCloseable {
    public interface Listener {
        void onUsbStatus(String message);
    }

    private final Activity activity;
    private final MidiRouter midiRouter;
    private final MidiDeviceSelectionController deviceSelectionController;
    private final BleMidiSearchController bleSearchController;
    private final Listener listener;
    private UsbMidiInput usbInput;
    private BleMidiInput bleInput;
    private boolean started;
    private boolean closed;

    public MidiInputCoordinator(Activity activity, MidiRouter midiRouter,
            MidiDeviceSelectionController deviceSelectionController,
            BleMidiSearchController bleSearchController, Listener listener) {
        if (activity == null || midiRouter == null || deviceSelectionController == null
                || bleSearchController == null || listener == null) {
            throw new IllegalArgumentException("Dependências das entradas MIDI são obrigatórias");
        }
        this.activity = activity;
        this.midiRouter = midiRouter;
        this.deviceSelectionController = deviceSelectionController;
        this.bleSearchController = bleSearchController;
        this.listener = listener;
    }

    public synchronized void start() {
        if (closed || started) return;
        started = true;
        usbInput = new UsbMidiInput(activity, new UsbMidiInput.Listener() {
            @Override public void onMidiMessage(Object source, int status, int data1, int data2) {
                midiRouter.send(source, status, data1, data2);
            }
            @Override public void onSourceDisconnected(Object source) {
                midiRouter.releaseSource(source);
            }
            @Override public void onDeviceStatus(String message) {
                activity.runOnUiThread(() -> {
                    if (!isActivityUnavailable()) listener.onUsbStatus(message);
                });
            }
            @Override public void onDevicesChanged(java.util.List<MidiDeviceInfo> devices) {
                activity.runOnUiThread(() -> {
                    if (!isActivityUnavailable()) deviceSelectionController.updateDevices(devices);
                });
            }
        });
        deviceSelectionController.setInput(usbInput);
        usbInput.start();

        bleInput = new BleMidiInput(activity, new BleMidiInput.Listener() {
            @Override public void onMidiMessage(Object source, int status, int data1, int data2) {
                midiRouter.send(source, status, data1, data2);
            }
            @Override public void onSourceDisconnected(Object source) {
                midiRouter.releaseSource(source);
            }
            @Override public void onDeviceStatus(String message) {
                activity.runOnUiThread(() -> {
                    if (!isActivityUnavailable()) bleSearchController.showStatus(message);
                });
            }
        });
        bleSearchController.setInput(bleInput);
        bleInput.start();
        bleSearchController.refresh();
    }

    public void onPermissionResult(int requestCode, int[] grantResults) {
        if (!closed) bleSearchController.onPermissionResult(requestCode, grantResults);
    }

    private boolean isActivityUnavailable() {
        return closed || activity.isFinishing() || activity.isDestroyed();
    }

    @Override public synchronized void close() {
        if (closed) return;
        closed = true;
        if (bleInput != null) {
            bleInput.close();
            bleInput = null;
        }
        if (usbInput != null) {
            usbInput.close();
            usbInput = null;
        }
    }
}
