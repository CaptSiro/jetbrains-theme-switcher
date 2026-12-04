package com.captsiro.themeswitch;

/**
 * What decides whether it is day or night
 */
public enum PhaseSource {
    /**
     * Sun's position at the programmer's location
     */
    SUN("Sunrise and sunset at my location"),

    /**
     * Operating system's light / dark preference, e.g. when another program already switches it on daylight
     */
    SYSTEM("System's light / dark preference");



    private final String label;



    PhaseSource(String label) {
        this.label = label;
    }



    @Override
    public String toString() {
        return this.label;
    }
}
