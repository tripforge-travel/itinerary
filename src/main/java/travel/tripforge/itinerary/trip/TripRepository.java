package travel.tripforge.itinerary.trip;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TripRepository extends MongoRepository<Trip, String> {

    Page<Trip> findByCustomerId(String customerId, Pageable pageable);
}
