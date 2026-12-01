package travel.tripforge.itinerary.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import travel.tripforge.itinerary.trip.TripService;

/** Builds "My trips" from the booking events. */
@Component
public class BookingEventsListener {

    public static final String CONFIRMED = "booking.confirmed";
    public static final String CANCELLED = "booking.cancelled";

    private static final Logger log = LoggerFactory.getLogger(BookingEventsListener.class);

    private final ObjectMapper mapper;
    private final TripService trips;

    public BookingEventsListener(ObjectMapper mapper, TripService trips) {
        this.mapper = mapper;
        this.trips = trips;
    }

    @KafkaListener(topics = CONFIRMED)
    public void onConfirmed(String payload) throws JsonProcessingException {
        BookingEvent event = read(payload);
        if (event != null) {
            trips.confirmed(event);
        }
    }

    @KafkaListener(topics = CANCELLED)
    public void onCancelled(String payload) throws JsonProcessingException {
        BookingEvent event = read(payload);
        if (event != null) {
            trips.cancelled(event);
        }
    }

    private BookingEvent read(String payload) throws JsonProcessingException {
        BookingEvent event = mapper.readValue(payload, BookingEvent.class);
        if (event.bookingId() == null || event.customerId() == null) {
            log.warn("Ignoring booking event without bookingId/customerId: {}", payload);
            return null;
        }
        return event;
    }
}
