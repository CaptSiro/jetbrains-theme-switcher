package com.captsiro.themeswitch.solar;

import java.time.LocalTime;

/**
 * Sunrise and sunset of a single day. Either of them is null when it does not happen that day (polar day / night)
 */
public record SunTimes(LocalTime sunrise, LocalTime sunset) {}
