package travel.tripforge.itinerary.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mongodb.client.result.UpdateResult;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import travel.tripforge.itinerary.events.BookingEvent;

class TripServiceTest {

    private final Instant now = Instant.parse("2026-03-01T10:00:00Z");
    private MongoTemplate mongo;
    private TripService service;

    @BeforeEach
    void setUp() {
        mongo = mock(MongoTemplate.class);
        service = new TripService(mongo, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static BookingEvent event() {
        return new BookingEvent("e-1", "b-1", "cust-1", "CONFIRMED", new BigDecimal("100.00"), "USD",
                List.of(new BookingEvent.Item("flights", "FL-1", "h-1", "LHR-JFK", "2026-03-12T09:00Z",
                        "2026-03-12T17:00Z", new BigDecimal("100.00"), "USD")),
                Instant.parse("2026-03-01T09:59:00Z"), null);
    }

    @Test
    void confirmedRefreshesAnExistingTrip() {
        when(mongo.updateFirst(any(Query.class), any(Update.class), eq(Trip.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.confirmed(event());

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongo).updateFirst(query.capture(), any(Update.class), eq(Trip.class));
        // never overwrites a cancelled trip
        assertThat(query.getValue().getQueryObject().get("status", Document.class).get("$ne"))
                .isEqualTo(TripStatus.CANCELLED);
        verify(mongo, never()).upsert(any(Query.class), any(Update.class), eq(Trip.class));
    }

    @Test
    void confirmedInsertsANewTripOnlyIfAbsent() {
        when(mongo.updateFirst(any(Query.class), any(Update.class), eq(Trip.class)))
                .thenReturn(UpdateResult.acknowledged(0, 0L, null));

        service.confirmed(event());

        ArgumentCaptor<Update> update = ArgumentCaptor.forClass(Update.class);
        verify(mongo).upsert(any(Query.class), update.capture(), eq(Trip.class));
        Document doc = update.getValue().getUpdateObject();
        assertThat(doc.keySet()).containsExactly("$setOnInsert");
        Document onInsert = (Document) doc.get("$setOnInsert");
        assertThat(onInsert.get("status")).isEqualTo(TripStatus.CONFIRMED);
        assertThat(onInsert.get("bookedAt")).isEqualTo(Instant.parse("2026-03-01T09:59:00Z"));
    }

    @Test
    void cancelledMarksTheTripCancelled() {
        service.cancelled(event());

        ArgumentCaptor<Update> update = ArgumentCaptor.forClass(Update.class);
        verify(mongo).upsert(any(Query.class), update.capture(), eq(Trip.class));
        Document set = (Document) update.getValue().getUpdateObject().get("$set");
        assertThat(set.get("status")).isEqualTo(TripStatus.CANCELLED);
        assertThat(set.get("cancelledAt")).isEqualTo(Instant.parse("2026-03-01T09:59:00Z"));
    }

    @Test
    void mapsItemTypes() {
        assertThat(TripService.items(event())).extracting(TripItem::type).containsExactly(ItemType.FLIGHT);
        assertThat(ItemType.parse("car")).isEqualTo(ItemType.CAR);
        assertThat(ItemType.parse("HOTELS")).isEqualTo(ItemType.HOTEL);
        assertThatThrownBy(() -> ItemType.parse("train")).isInstanceOf(IllegalArgumentException.class);
    }
}
