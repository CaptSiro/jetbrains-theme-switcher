package com.captsiro.themeswitch.settings;

import com.captsiro.themeswitch.Phase;
import com.captsiro.themeswitch.PhaseSource;
import com.captsiro.themeswitch.location.Location;
import com.captsiro.themeswitch.location.LocationMode;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;

@Service(Service.Level.APP)
@State(name = "ThemeSwitchSettings", storages = @Storage("theme-switch.xml"))
public final class ThemeSwitchSettings implements PersistentStateComponent<ThemeSwitchSettings.Data> {
    /**
     * Serialized form of the settings. Fields must stay public and mutable for the XML serializer
     */
    public static class Data {
        public boolean enabled = true;
        public PhaseSource phaseSource = PhaseSource.SUN;
        public LocationMode locationMode = LocationMode.AUTO_ONCE;

        public boolean hasLocation = false;
        public double latitude = 0;
        public double longitude = 0;
        public String locationLabel = "";

        /**
         * null means the IDE's default light / dark theme
         */
        public String dayThemeId = null;
        public String nightThemeId = null;
    }



    public static ThemeSwitchSettings getInstance() {
        return ApplicationManager.getApplication().getService(ThemeSwitchSettings.class);
    }



    private volatile Data data = new Data();



    @Override
    public Data getState() {
        return this.data;
    }

    @Override
    public void loadState(Data state) {
        this.data = state;
    }



    public boolean isEnabled() {
        return this.data.enabled;
    }

    public PhaseSource getPhaseSource() {
        return this.data.phaseSource == null
            ? PhaseSource.SUN
            : this.data.phaseSource;
    }

    public LocationMode getLocationMode() {
        return this.data.locationMode == null
            ? LocationMode.AUTO_ONCE
            : this.data.locationMode;
    }

    /**
     * @return stored location or null if none is known yet
     */
    public Location getLocation() {
        var data = this.data;

        if (!data.hasLocation || !Location.isValid(data.latitude, data.longitude)) {
            return null;
        }

        return new Location(data.latitude, data.longitude, data.locationLabel);
    }

    public void setLocation(Location location) {
        if (location == null) {
            this.data.hasLocation = false;
            return;
        }

        this.data.latitude = location.latitude();
        this.data.longitude = location.longitude();
        this.data.locationLabel = location.label();
        this.data.hasLocation = true;
    }

    public String getThemeId(Phase phase) {
        return phase == Phase.DAY
            ? this.data.dayThemeId
            : this.data.nightThemeId;
    }
}
