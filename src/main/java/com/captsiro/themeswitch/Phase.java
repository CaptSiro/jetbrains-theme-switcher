package com.captsiro.themeswitch;

public enum Phase {
    DAY,
    NIGHT;



    public static Phase from(boolean isDay) {
        return isDay ? DAY : NIGHT;
    }
}
