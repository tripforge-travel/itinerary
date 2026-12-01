package travel.tripforge.itinerary.events;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * The payload of {@code booking.confirmed} and {@code booking.cancelled} as this service reads it.
 * Unknown fields are ignored, so the booking team can add fields without breaking us.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingEvent(
        String eventId,
        String bookingId,
        String customerId,
        String status,
        @JsonAlias({"total", "amount"}) BigDecimal totalAmount,
        String currency,
        List<Item> items,
        @JsonAlias({"timestamp", "confirmedAt", "cancelledAt"}) Instant occurredAt,
        String reason) {

    public BookingEvent {
        items = items == null ? List.of() : List.copyOf(items);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            String type,
            @JsonAlias("id") String itemId,
            String holdId,
            String description,
            @JsonAlias({"startDate", "from"}) String startsAt,
            @JsonAlias({"endDate", "to"}) String endsAt,
            BigDecimal price,
            String currency) {
    }
}
