package travel.tripforge.itinerary.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import travel.tripforge.itinerary.trip.ItemType;

class InventoryClientTest {

    private MockRestServiceServer server;
    private InventoryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new InventoryClient(builder, new InventoryProperties("http://flights", "http://hotels",
                "http://cars", Duration.ofSeconds(1), Duration.ofSeconds(1)));
    }

    @Test
    void readsTheItemsStatus() {
        server.expect(requestTo("http://flights/items/FL-1"))
                .andRespond(withSuccess("{\"id\":\"FL-1\",\"status\":\"DELAYED\"}", MediaType.APPLICATION_JSON));

        assertThat(client.currentStatus(ItemType.FLIGHT, "FL-1")).isEqualTo("DELAYED");
        server.verify();
    }

    @Test
    void routesByItemType() {
        server.expect(requestTo("http://cars/items/CR-1"))
                .andRespond(withSuccess("{\"id\":\"CR-1\"}", MediaType.APPLICATION_JSON));

        assertThat(client.currentStatus(ItemType.CAR, "CR-1")).isEqualTo(InventoryClient.ACTIVE);
        server.verify();
    }

    @Test
    void anItemTheInventoryServiceStillReturnsIsActive() {
        server.expect(requestTo("http://flights/items/FL00001")).andRespond(withSuccess("""
                {"id":"FL00001","flightNumber":"TF1001","airline":"TripForge Air","origin":"LON","destination":"NYC",
                 "departureTime":"08:30","durationMinutes":480,"fare":412.50,"currency":"GBP"}""",
                MediaType.APPLICATION_JSON));

        assertThat(client.currentStatus(ItemType.FLIGHT, "FL00001")).isEqualTo(InventoryClient.ACTIVE);
        server.verify();
    }

    @Test
    void aMissingItemIsNotFound() {
        server.expect(requestTo("http://hotels/items/HT-1")).andRespond(withResourceNotFound());

        assertThat(client.currentStatus(ItemType.HOTEL, "HT-1")).isEqualTo(InventoryClient.NOT_FOUND);
    }

    @Test
    void aFailingServiceDegradesToUnknown() {
        server.expect(requestTo("http://flights/items/FL-1")).andRespond(withServerError());

        assertThat(client.currentStatus(ItemType.FLIGHT, "FL-1")).isEqualTo(InventoryClient.UNKNOWN);
    }
}
