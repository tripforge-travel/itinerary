package travel.tripforge.itinerary.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import travel.tripforge.itinerary.inventory.InventoryClient;

class TripQueryServiceTest {

    private final TripRepository repository = mock(TripRepository.class);
    private final InventoryClient inventory = mock(InventoryClient.class);
    private final TripQueryService service = new TripQueryService(repository, inventory, new TripsProperties(20, 100));

    private static Trip trip(TripStatus status) {
        return new Trip("b-1", "cust-1", status,
                List.of(new TripItem(ItemType.FLIGHT, "FL-1", "h-1", null, null, null, null, null),
                        new TripItem(ItemType.CAR, "CR-2", "h-2", null, null, null, null, null)),
                null, "USD", Instant.EPOCH, null, Instant.EPOCH);
    }

    @Test
    void getAddsEachItemsCurrentStatus() {
        when(repository.findById("b-1")).thenReturn(Optional.of(trip(TripStatus.CONFIRMED)));
        when(inventory.currentStatus(ItemType.FLIGHT, "FL-1")).thenReturn("DELAYED");
        when(inventory.currentStatus(ItemType.CAR, "CR-2")).thenReturn("AVAILABLE");

        TripView view = service.get("b-1");

        assertThat(view.items()).extracting(TripView.ItemView::currentStatus).containsExactly("DELAYED", "AVAILABLE");
    }

    @Test
    void cancelledTripsDoNotCallInventory() {
        when(repository.findById("b-1")).thenReturn(Optional.of(trip(TripStatus.CANCELLED)));

        assertThat(service.get("b-1").items()).allMatch(i -> "CANCELLED".equals(i.currentStatus()));
        verifyNoInteractions(inventory);
    }

    @Test
    void unknownTripThrows() {
        when(repository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("x")).isInstanceOf(TripNotFoundException.class);
    }

    @Test
    void listCapsThePageSizeAndSortsNewestFirst() {
        Page<Trip> page = new PageImpl<>(List.of(trip(TripStatus.CONFIRMED)));
        when(repository.findByCustomerId(eq("cust-1"), any())).thenReturn(page);

        Page<TripView> result = service.list("cust-1", 0, 5000);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByCustomerId(eq("cust-1"), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
        assertThat(pageable.getValue().getSort().getOrderFor("bookedAt").isDescending()).isTrue();
        assertThat(result.getContent()).singleElement().satisfies(t -> assertThat(t.items()).hasSize(2));
        verifyNoInteractions(inventory);
    }
}
