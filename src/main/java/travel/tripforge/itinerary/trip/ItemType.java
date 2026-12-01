package travel.tripforge.itinerary.trip;

import java.util.Locale;

public enum ItemType {
    FLIGHT,
    HOTEL,
    CAR;

    /** Accepts FLIGHT / flight / flights, and so on. */
    public static ItemType parse(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Item type is missing");
        }
        String v = value.trim().toUpperCase(Locale.ROOT);
        if (v.endsWith("S")) {
            v = v.substring(0, v.length() - 1);
        }
        return ItemType.valueOf(v);
    }
}
