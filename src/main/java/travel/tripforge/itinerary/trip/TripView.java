package travel.tripforge.itinerary.trip;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** A trip as shown to the customer; items carry their current status when it was looked up. */
public record TripView(
        String id,
        String customerId,
        TripStatus status,
        List<ItemView> items,
        BigDecimal totalAmount,
        String currency,
        Instant bookedAt,
        Instant cancelledAt) {

    public record ItemView(
            ItemType type,
            String itemId,
            String description,
            String startsAt,
            String endsAt,
            BigDecimal price,
            String currency,
            String currentStatus) {
    }

    public static TripView of(Trip trip, List<ItemView> items) {
        return new TripView(trip.id(), trip.customerId(), trip.status(), items, trip.totalAmount(),
                trip.currency(), trip.bookedAt(), trip.cancelledAt());
    }

    static ItemView item(TripItem i, String currentStatus) {
        return new ItemView(i.type(), i.itemId(), i.description(), i.startsAt(), i.endsAt(), i.price(),
                i.currency(), currentStatus);
    }
}
