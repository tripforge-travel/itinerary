package travel.tripforge.itinerary;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import travel.tripforge.itinerary.inventory.InventoryClient;

/** The context starts with no database or broker: listeners do not start, indexes are not created. */
@SpringBootTest(properties = {
    "spring.data.mongodb.auto-index-creation=false",
    "spring.kafka.listener.auto-startup=false"
})
class ItineraryApplicationTest {

    @Autowired
    InventoryClient inventory;

    @Test
    void contextLoads() {
        assertThat(inventory).isNotNull();
    }
}
