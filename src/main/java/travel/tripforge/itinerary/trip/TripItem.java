package travel.tripforge.itinerary.trip;

import java.math.BigDecimal;

/** One item of a trip: a flight, a hotel stay or a car rental, as booked. */
public record TripItem(
        ItemType type,
        String itemId,
        String holdId,
        String description,
        String startsAt,
        String endsAt,
        BigDecimal price,
        String currency) {
}
