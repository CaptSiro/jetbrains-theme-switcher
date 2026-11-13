package com.captsiro.themeswitch;

import com.intellij.ide.actions.QuickChangeLookAndFeel;
import com.intellij.ide.ui.LafManager;
import com.intellij.ide.ui.laf.UIThemeLookAndFeelInfo;

import java.util.ArrayList;
import java.util.List;

public final class Themes {
    private Themes() {}



    public static List<UIThemeLookAndFeelInfo> installed() {
        var themes = new ArrayList<UIThemeLookAndFeelInfo>();
        var iterator = LafManager.getInstance().getInstalledThemes().iterator();

        while (iterator.hasNext()) {
            themes.add(iterator.next());
        }

        return themes;
    }

    public static UIThemeLookAndFeelInfo find(String id) {
        if (id == null) {
            return null;
        }

        for (var theme : installed()) {
            if (theme.getId().equals(id)) {
                return theme;
            }
        }

        return null;
    }

    public static UIThemeLookAndFeelInfo defaultFor(Phase phase) {
        var lafManager = LafManager.getInstance();

        return phase == Phase.DAY
            ? lafManager.getDefaultLightLaf()
            : lafManager.getDefaultDarkLaf();
    }

    /**
     * Find theme by id, falling back to the IDE's default theme of given phase when it is not set or was uninstalled
     */
    public static UIThemeLookAndFeelInfo resolve(String id, Phase phase) {
        var theme = find(id);

        if (theme != null) {
            return theme;
        }

        return defaultFor(phase);
    }

    /**
     * Switch the IDE to given theme together with its associated editor color scheme. Must be called on EDT
     * @return false if the theme is already active
     */
    public static boolean apply(UIThemeLookAndFeelInfo theme) {
        var lafManager = LafManager.getInstance();
        var current = lafManager.getCurrentUIThemeLookAndFeel();

        if (current != null && current.getId().equals(theme.getId())) {
            return false;
        }

        // "Sync with OS" would switch the theme right back
        if (lafManager.getAutodetect()) {
            lafManager.setAutodetect(false);
        }

        QuickChangeLookAndFeel.switchLafAndUpdateUI(lafManager, theme, true);
        return true;
    }
}
