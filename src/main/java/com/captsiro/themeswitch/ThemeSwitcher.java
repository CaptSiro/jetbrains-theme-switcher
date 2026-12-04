package com.captsiro.themeswitch;

import com.captsiro.themeswitch.location.LocationDetector;
import com.captsiro.themeswitch.settings.ThemeSwitchSettings;
import com.captsiro.themeswitch.solar.SolarCalculator;
import com.captsiro.themeswitch.system.SystemTheme;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.util.concurrency.AppExecutorUtil;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Periodically compares the current phase with the last seen one and switches the theme when it changes. The phase
 * comes either from the sun's position at the programmer's location or from the system's light / dark preference.
 * <p>The theme is applied only when the phase <em>changes</em> (and once on start), so a theme picked manually
 * during the day is kept until the next sunrise / sunset</p>
 */
@Service(Service.Level.APP)
public final class ThemeSwitcher implements Disposable {
    public static final String NOTIFICATION_GROUP = "Theme Switch";

    private static final long CHECK_PERIOD_SECONDS = 60;
    private static final Logger LOG = Logger.getInstance(ThemeSwitcher.class);



    public static ThemeSwitcher getInstance() {
        return ApplicationManager.getApplication().getService(ThemeSwitcher.class);
    }



    private ScheduledFuture<?> task;
    private Runnable stopListening;
    private volatile Phase lastPhase;

    /**
     * Separate from the service's monitor, a slow system theme read must not block restart() on EDT
     */
    private final Object checkLock = new Object();



    /**
     * Resolve location according to the selected LocationMode and start switching. Called once on IDE start up
     */
    public void startUp() {
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            var settings = ThemeSwitchSettings.getInstance();

            var shouldDetect = settings.getPhaseSource() == PhaseSource.SUN && switch (settings.getLocationMode()) {
                case MANUAL -> false;
                case AUTO_ONCE -> settings.getLocation() == null;
                case AUTO_ON_STARTUP -> true;
            };

            if (shouldDetect) {
                this.detectLocation();
            }

            this.restart();
        });
    }

    /**
     * Restart periodic checks and immediately apply the theme matching the current phase
     */
    public synchronized void restart() {
        this.stop();

        if (!ThemeSwitchSettings.getInstance().isEnabled()) {
            return;
        }

        this.lastPhase = null;

        if (ThemeSwitchSettings.getInstance().getPhaseSource() == PhaseSource.SYSTEM) {
            this.stopListening = SystemTheme.listen(
                () -> AppExecutorUtil.getAppExecutorService().execute(this::check)
            );
        }

        this.task = AppExecutorUtil.getAppScheduledExecutorService().scheduleWithFixedDelay(
            this::check,
            0,
            CHECK_PERIOD_SECONDS,
            TimeUnit.SECONDS
        );
    }

    public synchronized void stop() {
        if (this.stopListening != null) {
            this.stopListening.run();
            this.stopListening = null;
        }

        if (this.task == null) {
            return;
        }

        this.task.cancel(false);
        this.task = null;
    }



    private void detectLocation() {
        var settings = ThemeSwitchSettings.getInstance();

        try {
            var location = LocationDetector.detect();
            settings.setLocation(location);
            LOG.info("Detected location: " + location.describe());
        } catch (IOException e) {
            LOG.warn("Could not detect location", e);

            var fallback = settings.getLocation() == null
                ? "Set your location manually in Settings | Appearance & Behavior | Theme Switch."
                : "Using last known location " + settings.getLocation().describe() + ".";

            notify("Could not detect your location. " + fallback, NotificationType.WARNING);
        }
    }

    private void check() {
        // Exception thrown from a scheduled task would silently cancel all further checks
        try {
            var settings = ThemeSwitchSettings.getInstance();
            if (!settings.isEnabled()) {
                return;
            }

            synchronized (this.checkLock) {
                var phase = currentPhase(settings);
                if (phase == null || phase == this.lastPhase) {
                    return;
                }

                this.lastPhase = phase;
                ApplicationManager.getApplication().invokeLater(
                    () -> this.apply(phase),
                    ModalityState.nonModal()
                );
            }
        } catch (RuntimeException e) {
            LOG.error("Theme switch check failed", e);
        }
    }

    private void apply(Phase phase) {
        if (!ThemeSwitchSettings.getInstance().isEnabled()) {
            return;
        }

        this.switchTo(phase);
    }

    /**
     * Apply the theme configured for given phase right away, even when automatic switching is off. Must be called
     * on EDT. Automatic switching keeps it until the next phase change
     */
    public void switchTo(Phase phase) {
        var settings = ThemeSwitchSettings.getInstance();
        var theme = Themes.resolve(settings.getThemeId(phase), phase);
        if (theme == null) {
            return;
        }

        if (Themes.apply(theme)) {
            LOG.info("Switched to " + phase + " theme: " + theme.getName());
        }
    }

    /**
     * @return null when the phase can not be determined (unknown location, unreadable system preference)
     */
    private static Phase currentPhase(ThemeSwitchSettings settings) {
        if (settings.getPhaseSource() == PhaseSource.SYSTEM) {
            return SystemTheme.phase();
        }

        var location = settings.getLocation();
        if (location == null) {
            return null;
        }

        return SolarCalculator.phase(location, Instant.now());
    }

    private static void notify(String content, NotificationType type) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup(NOTIFICATION_GROUP)
            .createNotification(content, type)
            .notify(null);
    }



    @Override
    public void dispose() {
        this.stop();
    }
}
