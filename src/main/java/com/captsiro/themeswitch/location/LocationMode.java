package com.captsiro.themeswitch.location;

public enum LocationMode {
    /**
     * Location is typed in by the user and never changes on its own
     */
    MANUAL("Set manually"),

    /**
     * Location is detected the first time it is needed and then kept
     */
    AUTO_ONCE("Detect automatically once"),

    /**
     * Location is detected on every IDE start up. The last known location is used when detection fails
     */
    AUTO_ON_STARTUP("Detect automatically on every IDE start up");



    private final String label;



    LocationMode(String label) {
        this.label = label;
    }



    public boolean isAutomatic() {
        return this != MANUAL;
    }

    @Override
    public String toString() {
        return this.label;
    }
}
