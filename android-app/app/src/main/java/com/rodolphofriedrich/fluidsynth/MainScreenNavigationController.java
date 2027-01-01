package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.view.View;
import android.widget.Button;

/** Controls top-level screen visibility and navigation-tab presentation. */
public final class MainScreenNavigationController {
    public static final int SCREEN_MIXER = 0;
    public static final int SCREEN_SETTINGS = 1;
    public static final int SCREEN_CS80 = 2;

    private final Activity activity;
    private final View mixerWorkspace;
    private final View settings;
    private final View cs80;
    private final View topControls;
    private final Button mixerTab;
    private final Button settingsTab;
    private final Button cs80Tab;
    private int currentScreen;

    public MainScreenNavigationController(Activity activity, View mixerWorkspace,
            View settings, View cs80, View topControls, Button mixerTab,
            Button settingsTab, Button cs80Tab, int initialScreen) {
        if (activity == null || mixerWorkspace == null || settings == null || cs80 == null
                || topControls == null || mixerTab == null || settingsTab == null
                || cs80Tab == null) {
            throw new IllegalArgumentException("Componentes de navegação não podem ser nulos");
        }
        this.activity = activity;
        this.mixerWorkspace = mixerWorkspace;
        this.settings = settings;
        this.cs80 = cs80;
        this.topControls = topControls;
        this.mixerTab = mixerTab;
        this.settingsTab = settingsTab;
        this.cs80Tab = cs80Tab;
        show(initialScreen);
    }

    public int getCurrentScreen() {
        return currentScreen;
    }

    public boolean isMixerVisible() {
        return currentScreen == SCREEN_MIXER;
    }

    public boolean isSettingsVisible() {
        return currentScreen == SCREEN_SETTINGS;
    }

    public boolean isCs80Visible() {
        return currentScreen == SCREEN_CS80;
    }

    public void show(int screen) {
        if (screen < SCREEN_MIXER || screen > SCREEN_CS80) {
            screen = SCREEN_MIXER;
        }
        currentScreen = screen;
        boolean mixerVisible = isMixerVisible();
        boolean settingsVisible = isSettingsVisible();
        boolean cs80Visible = isCs80Visible();

        mixerWorkspace.setVisibility(mixerVisible ? View.VISIBLE : View.GONE);
        settings.setVisibility(settingsVisible ? View.VISIBLE : View.GONE);
        cs80.setVisibility(cs80Visible ? View.VISIBLE : View.GONE);
        topControls.setVisibility(mixerVisible ? View.VISIBLE : View.GONE);

        NavigationTabFactory.update(activity, mixerTab, mixerVisible);
        NavigationTabFactory.update(activity, settingsTab, settingsVisible);
        NavigationTabFactory.update(activity, cs80Tab, cs80Visible);
        mixerTab.setContentDescription("Mixer e edição" + (mixerVisible ? " selecionado" : ""));
        settingsTab.setContentDescription("Ajustes"
                + (settingsVisible ? " selecionado" : ""));
        cs80Tab.setContentDescription("Editor CS-80" + (cs80Visible ? " selecionado" : ""));
    }
}
