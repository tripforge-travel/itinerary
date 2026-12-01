package travel.tripforge.itinerary.trip;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** A trip in "My trips". Its id is the booking id. */
@Document(collection = "trips")
@CompoundIndex(name = "customer_booked", def = "{'customerId': 1, 'bookedAt': -1}")
public record Trip(
        @Id String id,
        String customerId,
        TripStatus status,
        List<TripItem> items,
        BigDecimal totalAmount,
        String currency,
        Instant bookedAt,
        Instant cancelledAt,
        Instant updatedAt) {

    public Trip {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
