package com.captsiro.themeswitch.actions;

import com.captsiro.themeswitch.Phase;
import com.captsiro.themeswitch.ThemeSwitcher;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import org.jetbrains.annotations.NotNull;

/**
 * Apply the day / night theme from the Theme Switch settings right now. Automatic switching keeps it until the
 * next phase change
 */
public abstract class SwitchThemeNowAction extends AnAction implements DumbAware {
    public static final class Light extends SwitchThemeNowAction {
        public Light() {
            super(Phase.DAY);
        }
    }

    public static final class Dark extends SwitchThemeNowAction {
        public Dark() {
            super(Phase.NIGHT);
        }
    }



    private final Phase phase;



    protected SwitchThemeNowAction(Phase phase) {
        this.phase = phase;
    }



    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        ThemeSwitcher.getInstance().switchTo(this.phase);
    }
}
