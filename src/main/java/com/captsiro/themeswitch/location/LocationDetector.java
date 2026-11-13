package com.captsiro.themeswitch.location;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.util.io.HttpRequests;

import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Detects approximate location of the machine from its public IP address.
 * <p>City level precision is more than enough for sunrise / sunset, which shifts by roughly
 * 4 minutes per degree of longitude</p>
 * <p><strong>NOTE</strong>: Performs blocking network IO, never call it on EDT</p>
 */
public final class LocationDetector {
    /**
     * IP geolocation services queried in order until one succeeds. Neither requires an API key and both
     * respond with a flat JSON object containing <code>latitude</code> and <code>longitude</code>
     */
    public static final List<String> PROVIDERS = List.of(
        "https://ipapi.co/json/",
        "https://ipwho.is/"
    );

    private static final int TIMEOUT_MILLIS = 5_000;
    private static final Logger LOG = Logger.getInstance(LocationDetector.class);



    private LocationDetector() {}



    public static Location detect() throws IOException {
        IOException failure = null;

        for (var provider : PROVIDERS) {
            try {
                return query(provider);
            } catch (IOException e) {
                LOG.info("Location provider " + provider + " failed: " + e.getMessage());
                failure = e;
            }
        }

        throw new IOException("All location providers failed", failure);
    }

    private static Location query(String url) throws IOException {
        var body = HttpRequests.request(url)
            .accept("application/json")
            .connectTimeout(TIMEOUT_MILLIS)
            .readTimeout(TIMEOUT_MILLIS)
            .readString();

        return parse(body);
    }



    /**
     * Parse provider's response. The responses are small and flat, so simple patterns are used instead of a
     * JSON library to avoid depending on platform internals
     */
    static Location parse(String json) throws IOException {
        // ipwho.is: "success": false, ipapi.co: "error": true
        if ("false".equals(findValue(json, "success")) || "true".equals(findValue(json, "error"))) {
            var reason = findString(json, "reason");
            if (reason == null) {
                reason = findString(json, "message");
            }

            throw new IOException("Provider refused request: " + (reason == null ? "unknown reason" : reason));
        }

        var latitude = Location.parseCoordinate(findValue(json, "latitude"));
        var longitude = Location.parseCoordinate(findValue(json, "longitude"));

        if (latitude == null || longitude == null) {
            throw new IOException("Response does not contain coordinates");
        }

        if (!Location.isValid(latitude, longitude)) {
            throw new IOException("Response contains invalid coordinates: " + latitude + ", " + longitude);
        }

        return new Location(latitude, longitude, createLabel(json));
    }

    private static String createLabel(String json) {
        var city = findString(json, "city");
        var country = findString(json, "country_name");
        if (country == null) {
            country = findString(json, "country");
        }

        if (city == null || city.isBlank()) {
            return country == null ? "" : country;
        }

        if (country == null || country.isBlank()) {
            return city;
        }

        return city + ", " + country;
    }

    /**
     * @return raw (unquoted) value of a top level number / boolean field, or null
     */
    private static String findValue(String json, String key) {
        var matcher = Pattern
            .compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*([-+0-9.eE]+|true|false)")
            .matcher(json);

        return matcher.find() ? matcher.group(1) : null;
    }

    /**
     * @return value of a string field, or null
     */
    private static String findString(String json, String key) {
        var matcher = Pattern
            .compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
            .matcher(json);

        return matcher.find() ? matcher.group(1) : null;
    }
}
