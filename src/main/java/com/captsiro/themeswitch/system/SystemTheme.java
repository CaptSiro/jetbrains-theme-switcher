package com.captsiro.themeswitch.system;

import com.captsiro.themeswitch.Phase;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.configurations.GeneralCommandLine;
import com.intellij.execution.util.ExecUtil;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.util.SystemInfo;

import java.awt.*;
import java.beans.PropertyChangeListener;

/**
 * Reads the operating system's light / dark preference.
 * <p>The IDE has its own detector, but it is internal API. On Windows the JetBrains Runtime publishes the
 * preference as a desktop property, which also notifies about changes. Elsewhere the preference is read with
 * a short command</p>
 */
public final class SystemTheme {
    private SystemTheme() {}



    private static final String WINDOWS_LIGHT_THEME_PROPERTY = "win.lightTheme.on";
    private static final int COMMAND_TIMEOUT_MS = 3000;
    private static final Logger LOG = Logger.getInstance(SystemTheme.class);



    /**
     * @return DAY for a light system theme, NIGHT for a dark one, or null if the preference can not be read
     */
    public static Phase phase() {
        var isDark = isDark();

        if (isDark == null) {
            return null;
        }

        return Phase.from(!isDark);
    }

    /**
     * @return null if the preference can not be read on this system
     */
    public static Boolean isDark() {
        try {
            if (SystemInfo.isWindows) {
                return isWindowsDark();
            }

            if (SystemInfo.isMac) {
                return isMacDark();
            }

            if (SystemInfo.isLinux) {
                return isLinuxDark();
            }
        } catch (ExecutionException | RuntimeException e) {
            LOG.warn("Could not read system theme", e);
        }

        return null;
    }

    /**
     * Call given listener whenever the system preference changes. Only Windows reports changes, other systems
     * have to be polled
     * @return function that removes the listener
     */
    public static Runnable listen(Runnable listener) {
        if (!SystemInfo.isWindows) {
            return () -> {};
        }

        var toolkit = Toolkit.getDefaultToolkit();
        PropertyChangeListener propertyListener = event -> listener.run();

        toolkit.addPropertyChangeListener(WINDOWS_LIGHT_THEME_PROPERTY, propertyListener);
        return () -> toolkit.removePropertyChangeListener(WINDOWS_LIGHT_THEME_PROPERTY, propertyListener);
    }



    private static Boolean isWindowsDark() throws ExecutionException {
        if (Toolkit.getDefaultToolkit().getDesktopProperty(WINDOWS_LIGHT_THEME_PROPERTY) instanceof Boolean isLight) {
            return !isLight;
        }

        // Not running on the JetBrains Runtime
        var output = run(
            "reg", "query",
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "/v", "AppsUseLightTheme"
        );

        if (output == null) {
            return null;
        }

        if (output.contains("0x0")) {
            return true;
        }

        if (output.contains("0x1")) {
            return false;
        }

        return null;
    }

    private static Boolean isMacDark() throws ExecutionException {
        // Prints "Dark" in dark mode, fails when the key is missing in light mode
        var result = ExecUtil.execAndGetOutput(
            new GeneralCommandLine("defaults", "read", "-g", "AppleInterfaceStyle"),
            COMMAND_TIMEOUT_MS
        );

        if (result.isTimeout()) {
            return null;
        }

        return result.getExitCode() == 0 && result.getStdout().trim().equalsIgnoreCase("dark");
    }

    private static Boolean isLinuxDark() throws ExecutionException {
        var colorScheme = run("gsettings", "get", "org.gnome.desktop.interface", "color-scheme");

        if (colorScheme != null && colorScheme.contains("prefer-dark")) {
            return true;
        }

        if (colorScheme != null && colorScheme.contains("prefer-light")) {
            return false;
        }

        // Older desktops only have a theme name, e.g. 'Adwaita-dark'
        var theme = run("gsettings", "get", "org.gnome.desktop.interface", "gtk-theme");

        if (theme == null) {
            return null;
        }

        return theme.toLowerCase().contains("dark");
    }

    /**
     * @return standard output, or null when the command failed
     */
    private static String run(String... command) throws ExecutionException {
        var result = ExecUtil.execAndGetOutput(new GeneralCommandLine(command), COMMAND_TIMEOUT_MS);

        if (result.isTimeout() || result.getExitCode() != 0) {
            return null;
        }

        return result.getStdout();
    }
}
