package com.captsiro.themeswitch.solar;

import com.captsiro.themeswitch.Phase;
import com.captsiro.themeswitch.location.Location;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SolarCalculatorTest {
    private static final Location PRAGUE = new Location(50.0755, 14.4378);
    private static final Location LONDON = new Location(51.5074, -0.1278);
    private static final Location SYDNEY = new Location(-33.8688, 151.2093);
    private static final Location TROMSO = new Location(69.6496, 18.9560);

    /**
     * Reference times (timeanddate.com) may differ by a minute or two from this low precision model
     */
    private static final long TOLERANCE_MINUTES = 3;



    private static void assertNear(String expected, LocalTime actual) {
        assertNotNull(actual);

        var difference = Duration.between(LocalTime.parse(expected), actual).abs();
        assertTrue(
            difference.toMinutes() <= TOLERANCE_MINUTES,
            "expected ~" + expected + " but was " + actual
        );
    }



    @Test
    void summerSolsticePrague() {
        var times = SolarCalculator.sunTimes(PRAGUE, LocalDate.of(2024, 6, 21), ZoneId.of("Europe/Prague"));

        assertNear("04:52", times.sunrise());
        assertNear("21:15", times.sunset());
    }

    @Test
    void equinoxLondon() {
        var times = SolarCalculator.sunTimes(LONDON, LocalDate.of(2024, 3, 20), ZoneId.of("Europe/London"));

        assertNear("06:02", times.sunrise());
        assertNear("18:14", times.sunset());
    }

    @Test
    void southernHemisphereSummer() {
        var times = SolarCalculator.sunTimes(SYDNEY, LocalDate.of(2024, 12, 21), ZoneId.of("Australia/Sydney"));

        assertNear("05:41", times.sunrise());
        assertNear("20:05", times.sunset());
    }

    @Test
    void polarNight() {
        var zone = ZoneId.of("Europe/Oslo");
        var times = SolarCalculator.sunTimes(TROMSO, LocalDate.of(2024, 12, 21), zone);

        assertNull(times.sunrise());
        assertNull(times.sunset());

        var noon = ZonedDateTime.of(2024, 12, 21, 12, 0, 0, 0, zone).toInstant();
        assertEquals(Phase.NIGHT, SolarCalculator.phase(TROMSO, noon));
    }

    @Test
    void polarDay() {
        var zone = ZoneId.of("Europe/Oslo");
        var midnight = ZonedDateTime.of(2024, 6, 21, 0, 30, 0, 0, zone).toInstant();

        assertEquals(Phase.DAY, SolarCalculator.phase(TROMSO, midnight));
    }

    @Test
    void phaseFollowsSun() {
        var zone = ZoneId.of("Europe/Prague");
        var morning = ZonedDateTime.of(2024, 1, 15, 6, 0, 0, 0, zone).toInstant();
        var noon = ZonedDateTime.of(2024, 1, 15, 12, 0, 0, 0, zone).toInstant();
        var evening = ZonedDateTime.of(2024, 1, 15, 18, 0, 0, 0, zone).toInstant();

        assertEquals(Phase.NIGHT, SolarCalculator.phase(PRAGUE, morning));
        assertEquals(Phase.DAY, SolarCalculator.phase(PRAGUE, noon));
        assertEquals(Phase.NIGHT, SolarCalculator.phase(PRAGUE, evening));
    }
}
