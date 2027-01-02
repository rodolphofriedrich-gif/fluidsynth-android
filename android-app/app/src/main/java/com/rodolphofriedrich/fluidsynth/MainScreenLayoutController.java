package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.view.View;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Builds the top-level screen host, navigation and responsive mixer workspace. */
public final class MainScreenLayoutController {
    public interface Listener {
        void onScreenSelected(int screen);
        void onEffectsOpenChanged(boolean open);
    }

    public static final class Layout {
        public final LinearLayout root;
        public final EffectsWorkspaceController effectsWorkspaceController;
        public final MainScreenNavigationController navigationController;
        public final ResponsiveLayoutController responsiveLayoutController;

        private Layout(LinearLayout root, EffectsWorkspaceController effectsWorkspaceController,
                MainScreenNavigationController navigationController,
                ResponsiveLayoutController responsiveLayoutController) {
            this.root = root;
            this.effectsWorkspaceController = effectsWorkspaceController;
            this.navigationController = navigationController;
            this.responsiveLayoutController = responsiveLayoutController;
        }
    }

    private final Activity activity;
    private final MidiScreen midiScreen;
    private final TimbreScreen timbreScreen;
    private final EffectsScreen effectsScreen;
    private final SettingsScreen settingsScreen;
    private final Cs80Screen cs80Screen;
    private final TextView operationStatus;
    private final boolean effectsInitiallyOpen;
    private final int initialScreen;
    private final Listener listener;

    public MainScreenLayoutController(Activity activity, MidiScreen midiScreen,
            TimbreScreen timbreScreen, EffectsScreen effectsScreen,
            SettingsScreen settingsScreen, Cs80Screen cs80Screen,
            TextView operationStatus, boolean effectsInitiallyOpen,
            int initialScreen, Listener listener) {
        if (activity == null || midiScreen == null || timbreScreen == null
                || effectsScreen == null || settingsScreen == null || cs80Screen == null
                || operationStatus == null || listener == null) {
            throw new IllegalArgumentException("Dependências da composição de telas são obrigatórias");
        }
        this.activity = activity;
        this.midiScreen = midiScreen;
        this.timbreScreen = timbreScreen;
        this.effectsScreen = effectsScreen;
        this.settingsScreen = settingsScreen;
        this.cs80Screen = cs80Screen;
        this.operationStatus = operationStatus;
        this.effectsInitiallyOpen = effectsInitiallyOpen;
        this.initialScreen = initialScreen;
        this.listener = listener;
    }

    public Layout build() {
        settingsScreen.addInstrumentButton(midiScreen.selectInstrumentButton);
        midiScreen.setInspector(timbreScreen.detachContent());
        midiScreen.setProcessingPanels(effectsScreen.scrollView, cs80Screen.scrollView);
        ScrollView midiScroll = midiScreen.scrollView;
        ScrollView settingsScroll = settingsScreen.scrollView;
        ScrollView effectsScroll = effectsScreen.scrollView;
        ScrollView cs80Scroll = cs80Screen.scrollView;
        int navigationSafeSpace = AppUi.dp(activity, 48);
        for (ScrollView scroll : new ScrollView[]{
                midiScroll, settingsScroll, effectsScroll, cs80Scroll}) {
            scroll.setClipToPadding(false);
            scroll.setPadding(0, 0, 0, navigationSafeSpace);
        }
        midiScreen.inspectorScrollView.setClipToPadding(false);
        midiScreen.inspectorScrollView.setPadding(0, 0, 0, AppUi.dp(activity, 8));

        LinearLayout mixerColumn = new LinearLayout(activity);
        mixerColumn.setOrientation(LinearLayout.VERTICAL);
        mixerColumn.setBackgroundColor(AppUi.BG);
        mixerColumn.addView(midiScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        if (midiScreen.addChannelRow.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) midiScreen.addChannelRow.getParent())
                    .removeView(midiScreen.addChannelRow);
        }
        midiScreen.addChannelRow.setPadding(AppUi.dp(activity, 4), 0,
                AppUi.dp(activity, 4), AppUi.dp(activity, 2));
        mixerColumn.addView(midiScreen.addChannelRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(activity, 48)));

        LinearLayout workspace = new LinearLayout(activity);
        workspace.setOrientation(LinearLayout.HORIZONTAL);
        workspace.setBackgroundColor(AppUi.BG);
        workspace.addView(mixerColumn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        EffectsWorkspaceController effectsWorkspaceController =
                new EffectsWorkspaceController(activity, workspace, mixerColumn,
                        effectsScroll, midiScreen.effectsToggleButton);
        effectsWorkspaceController.setOpen(false);
        ResponsiveLayoutController responsiveLayoutController =
                new ResponsiveLayoutController(activity, midiScreen, timbreScreen,
                        effectsScreen, effectsWorkspaceController);
        LinearLayout screenHost = new LinearLayout(activity);
        screenHost.setOrientation(LinearLayout.VERTICAL);
        screenHost.setBackgroundColor(AppUi.BG);
        screenHost.addView(midiScreen.topControls, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        if (midiScreen.bankControls.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) midiScreen.bankControls.getParent())
                    .removeView(midiScreen.bankControls);
        }
        screenHost.addView(midiScreen.bankControls, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        screenHost.addView(workspace, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        screenHost.addView(settingsScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        operationStatus.setPadding(AppUi.dp(activity, 12), AppUi.dp(activity, 3),
                AppUi.dp(activity, 12), AppUi.dp(activity, 3));
        operationStatus.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        operationStatus.setVisibility(View.GONE);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.setMargins(AppUi.dp(activity, 16), AppUi.dp(activity, 2),
                AppUi.dp(activity, 16), AppUi.dp(activity, 2));
        operationStatus.setMaxLines(1);
        operationStatus.setEllipsize(android.text.TextUtils.TruncateAt.END);
        operationStatus.setGravity(Gravity.CENTER_VERTICAL);
        operationStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        screenHost.addView(operationStatus, 0, statusParams);

        Button midiTab = NavigationTabFactory.create(activity, "♫", "Mixer/Edição",
                initialScreen == MainScreenNavigationController.SCREEN_MIXER,
                "Mixer e edição");
        Button settingsTab = NavigationTabFactory.create(activity, "⚙", "Ajustes",
                initialScreen == MainScreenNavigationController.SCREEN_SETTINGS,
                "Ajustes");
        Button cs80Tab = NavigationTabFactory.create(activity, "〰", "CS-80",
                false, "CS-80 disponível em Controles");
        midiTab.setVisibility(View.GONE);
        settingsTab.setVisibility(View.GONE);
        cs80Tab.setVisibility(View.GONE);

        MainScreenNavigationController navigationController =
                new MainScreenNavigationController(activity, workspace, settingsScroll,
                        cs80Scroll, midiScreen.topControls, midiTab, settingsTab, cs80Tab,
                        initialScreen);
        midiScreen.settingsButton.setOnClickListener(view -> listener.onScreenSelected(
                navigationController.isSettingsVisible()
                        ? MainScreenNavigationController.SCREEN_MIXER
                        : MainScreenNavigationController.SCREEN_SETTINGS));

        screenHost.setBackgroundColor(AppUi.BG);
        SystemInsetsController.applyTo(screenHost);
        screenHost.requestApplyInsets();

        return new Layout(screenHost, effectsWorkspaceController,
                navigationController, responsiveLayoutController);
    }
}
