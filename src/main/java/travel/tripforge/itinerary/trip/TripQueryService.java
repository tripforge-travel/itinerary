package travel.tripforge.itinerary.trip;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import travel.tripforge.itinerary.inventory.InventoryClient;

@Service
public class TripQueryService {

    private final TripRepository repository;
    private final InventoryClient inventory;
    private final TripsProperties props;

    public TripQueryService(TripRepository repository, InventoryClient inventory, TripsProperties props) {
        this.repository = repository;
        this.inventory = inventory;
        this.props = props;
    }

    /** "My trips": the customer's trips, newest booking first, as stored (no inventory calls). */
    public Page<TripView> list(String customerId, int page, Integer size) {
        int pageSize = Math.min(size == null ? props.defaultPageSize() : Math.max(1, size), props.maxPageSize());
        PageRequest request = PageRequest.of(Math.max(0, page), pageSize, Sort.by(Sort.Direction.DESC, "bookedAt"));
        return repository.findByCustomerId(customerId, request)
                .map(trip -> TripView.of(trip, trip.items().stream().map(i -> TripView.item(i, null)).toList()));
    }

    /** One trip, with each item's current status from flights, hotels or cars. */
    public TripView get(String id) {
        Trip trip = repository.findById(id).orElseThrow(() -> new TripNotFoundException(id));
        List<TripView.ItemView> items = trip.items().stream()
                .map(i -> TripView.item(i, trip.status() == TripStatus.CANCELLED
                        ? TripStatus.CANCELLED.name()
                        : inventory.currentStatus(i.type(), i.itemId())))
                .toList();
        return TripView.of(trip, items);
    }
}
