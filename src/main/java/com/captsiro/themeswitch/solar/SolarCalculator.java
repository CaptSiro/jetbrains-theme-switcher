package com.captsiro.themeswitch.solar;

import com.captsiro.themeswitch.Phase;
import com.captsiro.themeswitch.location.Location;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Low precision (~0.01°) solar position based on the NOAA / Astronomical Almanac approximation.
 * <p>Day and night are decided by the sun's elevation, not by precomputed sunrise / sunset, so polar
 * day and polar night are handled without special cases</p>
 */
public final class SolarCalculator {
    /**
     * Elevation of the sun's centre at sunrise / sunset, corrected for atmospheric refraction and the sun's radius
     */
    public static final double HORIZON = -0.833;

    private static final double MILLIS_PER_DAY = 86_400_000.0;
    private static final double JULIAN_UNIX_EPOCH = 2440587.5;
    private static final double JULIAN_J2000 = 2451545.0;



    private SolarCalculator() {}



    /**
     * Elevation of the sun's centre above the horizon in degrees
     */
    public static double elevation(double latitude, double longitude, Instant instant) {
        var n = instant.toEpochMilli() / MILLIS_PER_DAY + JULIAN_UNIX_EPOCH - JULIAN_J2000;

        var meanLongitude = normalize(280.460 + 0.9856474 * n);
        var meanAnomaly = Math.toRadians(normalize(357.528 + 0.9856003 * n));
        var eclipticLongitude = Math.toRadians(
            meanLongitude
                + 1.915 * Math.sin(meanAnomaly)
                + 0.020 * Math.sin(2 * meanAnomaly)
        );
        var obliquity = Math.toRadians(23.439 - 0.0000004 * n);

        var rightAscension = Math.atan2(
            Math.cos(obliquity) * Math.sin(eclipticLongitude),
            Math.cos(eclipticLongitude)
        );
        var declination = Math.asin(Math.sin(obliquity) * Math.sin(eclipticLongitude));

        var localSiderealTime = normalize((18.697374558 + 24.06570982441908 * n) * 15 + longitude);
        var hourAngle = Math.toRadians(localSiderealTime) - rightAscension;

        var lat = Math.toRadians(latitude);
        return Math.toDegrees(Math.asin(
            Math.sin(lat) * Math.sin(declination)
                + Math.cos(lat) * Math.cos(declination) * Math.cos(hourAngle)
        ));
    }

    public static boolean isDay(Location location, Instant instant) {
        return elevation(location.latitude(), location.longitude(), instant) > HORIZON;
    }

    public static Phase phase(Location location, Instant instant) {
        return Phase.from(isDay(location, instant));
    }

    /**
     * Find sunrise and sunset of given day in given time zone with a precision of one minute
     */
    public static SunTimes sunTimes(Location location, LocalDate date, ZoneId zone) {
        var time = date.atStartOfDay(zone);
        var end = date.plusDays(1).atStartOfDay(zone);

        LocalTime sunrise = null;
        LocalTime sunset = null;
        var previous = isDay(location, time.toInstant());

        while (time.isBefore(end)) {
            time = time.plusMinutes(1);
            var current = isDay(location, time.toInstant());

            if (current == previous) {
                continue;
            }

            if (current && sunrise == null) {
                sunrise = time.toLocalTime();
            } else if (!current && sunset == null) {
                sunset = time.toLocalTime();
            }

            previous = current;
        }

        return new SunTimes(sunrise, sunset);
    }



    private static double normalize(double degrees) {
        var result = degrees % 360;
        return result < 0 ? result + 360 : result;
    }
}
