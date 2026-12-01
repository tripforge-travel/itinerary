package travel.tripforge.itinerary.trip;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "itinerary.trips")
public record TripsProperties(@DefaultValue("20") int defaultPageSize, @DefaultValue("100") int maxPageSize) {
}
