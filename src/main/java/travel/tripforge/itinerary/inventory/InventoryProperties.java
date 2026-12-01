package travel.tripforge.itinerary.inventory;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Where the inventory services are, for the current status of each trip item. */
@ConfigurationProperties(prefix = "itinerary.inventory")
public record InventoryProperties(
        String flightsUrl,
        String hotelsUrl,
        String carsUrl,
        @DefaultValue("2s") Duration connectTimeout,
        @DefaultValue("5s") Duration readTimeout) {
}
