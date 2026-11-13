package com.captsiro.themeswitch.location;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class LocationDetectorTest {
    @Test
    void parseIpapi() throws IOException {
        var location = LocationDetector.parse("""
            {
                "ip": "203.0.113.1",
                "city": "Prague",
                "country_name": "Czechia",
                "country": "CZ",
                "latitude": 50.0880,
                "longitude": 14.4208
            }
            """);

        assertEquals(50.0880, location.latitude(), 1e-9);
        assertEquals(14.4208, location.longitude(), 1e-9);
        assertEquals("Prague, Czechia", location.label());
    }

    @Test
    void parseIpwho() throws IOException {
        var location = LocationDetector.parse("""
            {"ip":"203.0.113.1","success":true,"country":"Australia","city":"Sydney","latitude":-33.8688197,"longitude":151.2092955,"connection":{"asn":1}}
            """);

        assertEquals(-33.8688197, location.latitude(), 1e-9);
        assertEquals(151.2092955, location.longitude(), 1e-9);
        assertEquals("Sydney, Australia", location.label());
    }

    @Test
    void rateLimited() {
        var exception = assertThrows(IOException.class, () -> LocationDetector.parse("""
            {"error": true, "reason": "RateLimited", "message": "Too many requests"}
            """));

        assertTrue(exception.getMessage().contains("RateLimited"));
    }

    @Test
    void failedLookup() {
        assertThrows(IOException.class, () -> LocationDetector.parse("""
            {"ip":"127.0.0.1","success":false,"message":"Reserved range"}
            """));
    }

    @Test
    void missingCoordinates() {
        assertThrows(IOException.class, () -> LocationDetector.parse("{\"city\": \"Nowhere\"}"));
    }
}
