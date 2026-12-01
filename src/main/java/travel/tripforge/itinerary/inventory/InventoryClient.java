package travel.tripforge.itinerary.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.EnumMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import travel.tripforge.itinerary.trip.ItemType;

/**
 * Reads an item's current status from flights, hotels or cars ({@code GET /items/{id}}). The inventory
 * services' items have no status field: an item they still return is {@link #ACTIVE}, one they answer 404
 * for is {@link #NOT_FOUND} (a {@code status} field, should an item ever carry one, wins).
 * A failed lookup does not fail the trip page: the item shows status UNKNOWN.
 */
@Component
public class InventoryClient {

    public static final String ACTIVE = "ACTIVE";
    public static final String UNKNOWN = "UNKNOWN";
    public static final String NOT_FOUND = "NOT_FOUND";

    private static final Logger log = LoggerFactory.getLogger(InventoryClient.class);

    private final Map<ItemType, RestClient> clients = new EnumMap<>(ItemType.class);

    public InventoryClient(RestClient.Builder builder, InventoryProperties props) {
        clients.put(ItemType.FLIGHT, builder.clone().baseUrl(props.flightsUrl()).build());
        clients.put(ItemType.HOTEL, builder.clone().baseUrl(props.hotelsUrl()).build());
        clients.put(ItemType.CAR, builder.clone().baseUrl(props.carsUrl()).build());
    }

    public String currentStatus(ItemType type, String itemId) {
        if (itemId == null) {
            return UNKNOWN;
        }
        try {
            JsonNode item = clients.get(type).get().uri("/items/{id}", itemId).retrieve().body(JsonNode.class);
            if (item == null) {
                return UNKNOWN;
            }
            return item.hasNonNull("status") ? item.get("status").asText() : ACTIVE;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                return NOT_FOUND;
            }
            log.warn("Status lookup for {} {} failed: {}", type, itemId, e.getStatusCode());
            return UNKNOWN;
        } catch (RestClientException e) {
            log.warn("Status lookup for {} {} failed: {}", type, itemId, e.getMessage());
            return UNKNOWN;
        }
    }
}
