package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.midi.MidiDeviceInfo;
import android.os.Handler;
import android.os.Looper;

import java.lang.ref.WeakReference;

/** Process-lifetime owner of USB/BLE adapters with weakly attached Activity UI. */
public final class MidiInputCoordinator implements AutoCloseable {
    public interface Listener { void onUsbStatus(String message); }

    private final Context appContext;
    private final MidiRouter midiRouter;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private WeakReference<Activity> permissionHost = new WeakReference<>(null);
    private WeakReference<MidiDeviceSelectionController> deviceSelectionController = new WeakReference<>(null);
    private WeakReference<BleMidiSearchController> bleSearchController = new WeakReference<>(null);
    private WeakReference<Listener> listener = new WeakReference<>(null);
    private UsbMidiInput usbInput;
    private BleMidiInput bleInput;
    private boolean started;
    private boolean closed;

    public MidiInputCoordinator(Activity activity, MidiRouter midiRouter,
            MidiDeviceSelectionController deviceSelectionController,
            BleMidiSearchController bleSearchController, Listener listener) {
        if (activity == null || midiRouter == null) {
            throw new IllegalArgumentException("Activity e MidiRouter são obrigatórios");
        }
        appContext = activity.getApplicationContext();
        this.midiRouter = midiRouter;
        attachUi(activity, deviceSelectionController, bleSearchController, listener);
    }

    public synchronized void attachUi(Activity activity,
            MidiDeviceSelectionController deviceController,
            BleMidiSearchController bleController, Listener uiListener) {
        if (closed || activity == null) return;
        permissionHost = new WeakReference<>(activity);
        deviceSelectionController = new WeakReference<>(deviceController);
        bleSearchController = new WeakReference<>(bleController);
        listener = new WeakReference<>(uiListener);
        if (bleInput != null) {
            bleInput.setPermissionHost(activity);
            if (bleController != null) bleController.setInput(bleInput);
            bleInput.onPermissionHostAttached();
        }
        if (usbInput != null && deviceController != null) {
            deviceController.setInput(usbInput);
            deviceController.updateDevices(usbInput.getAvailableDevices());
        }
    }

    public synchronized void detachUi(Activity expectedActivity) {
        Activity current = permissionHost.get();
        if (expectedActivity != null && current != expectedActivity) return;
        permissionHost.clear();
        MidiDeviceSelectionController device = deviceSelectionController.get();
        if (device != null) device.setInput(null);
        BleMidiSearchController ble = bleSearchController.get();
        if (ble != null) ble.detach();
        if (bleInput != null) bleInput.setPermissionHost(null);
        deviceSelectionController.clear();
        bleSearchController.clear();
        listener.clear();
    }

    public synchronized void start() {
        if (closed || started) return;
        started = true;
        usbInput = new UsbMidiInput(appContext, new UsbMidiInput.Listener() {
            @Override public void onMidiMessage(Object source, int status, int data1, int data2) {
                midiRouter.send(source, status, data1, data2);
            }
            @Override public void onSourceDisconnected(Object source) {
                midiRouter.releaseSource(source);
            }
            @Override public void onDeviceStatus(String message) {
                dispatchUi(() -> {
                    Listener target = listener.get();
                    if (target != null) target.onUsbStatus(message);
                });
            }
            @Override public void onDevicesChanged(java.util.List<MidiDeviceInfo> devices) {
                dispatchUi(() -> {
                    MidiDeviceSelectionController target = deviceSelectionController.get();
                    if (target != null) target.updateDevices(devices);
                });
            }
        });
        MidiDeviceSelectionController device = deviceSelectionController.get();
        if (device != null) device.setInput(usbInput);
        usbInput.start();

        bleInput = new BleMidiInput(appContext, permissionHost.get(), new BleMidiInput.Listener() {
            @Override public void onMidiMessage(Object source, int status, int data1, int data2) {
                midiRouter.send(source, status, data1, data2);
            }
            @Override public void onSourceDisconnected(Object source) {
                midiRouter.releaseSource(source);
            }
            @Override public void onDeviceStatus(String message) {
                dispatchUi(() -> {
                    BleMidiSearchController target = bleSearchController.get();
                    if (target != null) target.showStatus(message);
                });
            }
        });
        BleMidiSearchController ble = bleSearchController.get();
        if (ble != null) ble.setInput(bleInput);
        bleInput.start();
        if (ble != null) ble.refresh();
    }

    private void dispatchUi(Runnable action) {
        mainHandler.post(() -> {
            if (closed) return;
            Activity host = permissionHost.get();
            if (host == null || host.isFinishing() || host.isDestroyed()) return;
            action.run();
        });
    }

    public void onPermissionResult(int requestCode, int[] grantResults) {
        BleMidiInput current = bleInput;
        if (closed || current == null || !current.handlesPermissionRequest(requestCode)) return;
        boolean granted = grantResults != null && grantResults.length > 0;
        if (grantResults != null) {
            for (int result : grantResults) granted &= result == PackageManager.PERMISSION_GRANTED;
        }
        current.onPermissionResult(granted);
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
        permissionHost.clear();
        deviceSelectionController.clear();
        bleSearchController.clear();
        listener.clear();
        started = false;
    }
}
