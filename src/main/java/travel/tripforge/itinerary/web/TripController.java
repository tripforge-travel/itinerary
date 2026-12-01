package travel.tripforge.itinerary.web;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.itinerary.trip.TripQueryService;
import travel.tripforge.itinerary.trip.TripView;

@RestController
@RequestMapping("/trips")
public class TripController {

    private final TripQueryService service;

    public TripController(TripQueryService service) {
        this.service = service;
    }

    @GetMapping
    public TripPage list(@RequestParam String customerId,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(required = false) Integer size) {
        return TripPage.of(service.list(customerId, page, size));
    }

    @GetMapping("/{id}")
    public TripView get(@PathVariable String id) {
        return service.get(id);
    }

    /** A page of trips (a stable JSON shape rather than Spring Data's Page). */
    public record TripPage(List<TripView> trips, int page, int size, long total) {

        static TripPage of(Page<TripView> p) {
            return new TripPage(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements());
        }
    }
}
