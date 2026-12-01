package travel.tripforge.itinerary.trip;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import travel.tripforge.itinerary.events.BookingEvent;

/**
 * Applies booking events to "My trips". Both operations are idempotent (events may be
 * delivered more than once) and "cancelled" is final: a late or repeated "confirmed" never
 * brings a cancelled trip back.
 */
@Service
public class TripService {

    private static final Logger log = LoggerFactory.getLogger(TripService.class);

    private final MongoTemplate mongo;
    private final Clock clock;

    public TripService(MongoTemplate mongo, Clock clock) {
        this.mongo = mongo;
        this.clock = clock;
    }

    public void confirmed(BookingEvent event) {
        Instant now = clock.instant();
        Instant bookedAt = event.occurredAt() != null ? event.occurredAt() : now;
        List<TripItem> items = items(event);

        // an existing trip that is not cancelled: refresh it
        Update refresh = new Update()
                .set("customerId", event.customerId())
                .set("status", TripStatus.CONFIRMED)
                .set("items", items)
                .set("totalAmount", event.totalAmount())
                .set("currency", event.currency())
                .set("updatedAt", now);
        long matched = mongo.updateFirst(
                query(where("_id").is(event.bookingId()).and("status").ne(TripStatus.CANCELLED)),
                refresh, Trip.class).getMatchedCount();
        if (matched > 0) {
            return;
        }
        // a new trip (or a cancelled one, which this leaves alone)
        Update insert = new Update()
                .setOnInsert("customerId", event.customerId())
                .setOnInsert("status", TripStatus.CONFIRMED)
                .setOnInsert("items", items)
                .setOnInsert("totalAmount", event.totalAmount())
                .setOnInsert("currency", event.currency())
                .setOnInsert("bookedAt", bookedAt)
                .setOnInsert("updatedAt", now);
        mongo.upsert(query(where("_id").is(event.bookingId())), insert, Trip.class);
        log.info("Trip {} confirmed for customer {}", event.bookingId(), event.customerId());
    }

    public void cancelled(BookingEvent event) {
        Instant now = clock.instant();
        Instant cancelledAt = event.occurredAt() != null ? event.occurredAt() : now;
        Update update = new Update()
                .set("status", TripStatus.CANCELLED)
                .set("cancelledAt", cancelledAt)
                .set("updatedAt", now)
                // a cancellation for a booking we never saw confirmed still shows in "My trips"
                .setOnInsert("customerId", event.customerId())
                .setOnInsert("items", items(event))
                .setOnInsert("totalAmount", event.totalAmount())
                .setOnInsert("currency", event.currency())
                .setOnInsert("bookedAt", cancelledAt);
        mongo.upsert(query(where("_id").is(event.bookingId())), update, Trip.class);
        log.info("Trip {} cancelled for customer {}", event.bookingId(), event.customerId());
    }

    static List<TripItem> items(BookingEvent event) {
        return event.items().stream()
                .map(i -> new TripItem(ItemType.parse(i.type()), i.itemId(), i.holdId(), i.description(),
                        i.startsAt(), i.endsAt(), i.price(), i.currency()))
                .toList();
    }
}
