package com.captsiro.themeswitch;

import com.intellij.ide.AppLifecycleListener;

public final class ThemeSwitchStartup implements AppLifecycleListener {
    @Override
    public void appStarted() {
        ThemeSwitcher.getInstance().startUp();
    }
}
