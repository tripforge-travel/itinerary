package travel.tripforge.itinerary.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import travel.tripforge.itinerary.trip.TripService;

class BookingEventsListenerTest {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final TripService trips = mock(TripService.class);
    private final BookingEventsListener listener = new BookingEventsListener(mapper, trips);

    @Test
    void readsAConfirmedBooking() throws Exception {
        listener.onConfirmed("""
                {"bookingId":"b-1","customerId":"cust-000001","status":"CONFIRMED","total":812.40,
                 "currency":"GBP","occurredAt":"2026-03-01T10:00:00Z","somethingNew":true,
                 "items":[{"type":"flight","itemId":"FL-1","holdId":"h-1","startDate":"2026-03-12"},
                          {"type":"HOTEL","id":"HT-9"}]}
                """);

        ArgumentCaptor<BookingEvent> event = ArgumentCaptor.forClass(BookingEvent.class);
        verify(trips).confirmed(event.capture());
        assertThat(event.getValue().bookingId()).isEqualTo("b-1");
        assertThat(event.getValue().totalAmount()).isEqualByComparingTo(new BigDecimal("812.40"));
        assertThat(event.getValue().occurredAt()).isEqualTo(Instant.parse("2026-03-01T10:00:00Z"));
        assertThat(event.getValue().items()).hasSize(2);
        assertThat(event.getValue().items().get(0).startsAt()).isEqualTo("2026-03-12");
        assertThat(event.getValue().items().get(1).itemId()).isEqualTo("HT-9");
    }

    @Test
    void readsThePayloadBookingPublishes() throws Exception {
        // as booking's Kafka JsonSerializer writes it: occurredAt as epoch seconds, item dates as ISO strings
        listener.onConfirmed("""
                {"eventId":"e-1","type":"booking.confirmed","bookingId":"7b0e5a8e-0000-4000-8000-000000000001",
                 "customerId":"cust-000001","status":"CONFIRMED","totalAmount":812.40,"currency":"GBP",
                 "items":[{"type":"FLIGHT","itemId":"FL00001","quantity":1,"startDate":"2027-03-12","endDate":null,
                           "holdId":"h-1"},
                          {"type":"HOTEL","itemId":"HT00001","quantity":1,"startDate":"2027-03-12",
                           "endDate":"2027-03-19","holdId":"h-2"}],
                 "reason":null,"occurredAt":1803456000.123456789}
                """);

        ArgumentCaptor<BookingEvent> event = ArgumentCaptor.forClass(BookingEvent.class);
        verify(trips).confirmed(event.capture());
        assertThat(event.getValue().customerId()).isEqualTo("cust-000001");
        assertThat(event.getValue().totalAmount()).isEqualByComparingTo(new BigDecimal("812.40"));
        assertThat(event.getValue().occurredAt()).isEqualTo(Instant.ofEpochSecond(1803456000L, 123456789L));
        assertThat(event.getValue().items().get(1).startsAt()).isEqualTo("2027-03-12");
        assertThat(event.getValue().items().get(1).endsAt()).isEqualTo("2027-03-19");
        assertThat(event.getValue().items().get(1).holdId()).isEqualTo("h-2");
    }

    @Test
    void readsACancelledBooking() throws Exception {
        listener.onCancelled("{\"bookingId\":\"b-1\",\"customerId\":\"c\",\"reason\":\"payment declined\"}");

        verify(trips).cancelled(any());
    }

    @Test
    void ignoresAnEventWithoutIds() throws Exception {
        listener.onConfirmed("{\"status\":\"CONFIRMED\"}");

        verifyNoInteractions(trips);
    }
}
