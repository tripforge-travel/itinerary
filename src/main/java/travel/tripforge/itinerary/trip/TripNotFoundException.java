package travel.tripforge.itinerary.trip;

public class TripNotFoundException extends RuntimeException {

    public TripNotFoundException(String id) {
        super("Trip " + id + " not found");
    }
}
