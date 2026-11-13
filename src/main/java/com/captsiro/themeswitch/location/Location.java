package com.captsiro.themeswitch.location;

import java.util.Locale;

/**
 * World position in degrees. North and east are positive
 */
public record Location(double latitude, double longitude, String label) {
    public Location {
        if (!isValid(latitude, longitude)) {
            throw new IllegalArgumentException("Invalid coordinates: " + latitude + ", " + longitude);
        }

        if (label == null) {
            label = "";
        }
    }

    public Location(double latitude, double longitude) {
        this(latitude, longitude, "");
    }



    public static boolean isValid(double latitude, double longitude) {
        return latitude >= -90 && latitude <= 90
            && longitude >= -180 && longitude <= 180;
    }

    public static String formatCoordinate(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }

    /**
     * Parse coordinate typed by user. Accepts both '.' and ',' as decimal separator
     * @return parsed value or null if text is not a number
     */
    public static Double parseCoordinate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }



    public String describe() {
        var coordinates = formatCoordinate(this.latitude) + ", " + formatCoordinate(this.longitude);

        if (this.label.isEmpty()) {
            return coordinates;
        }

        return this.label + " (" + coordinates + ")";
    }
}
