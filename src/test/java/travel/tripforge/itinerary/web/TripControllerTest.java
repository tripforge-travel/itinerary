package travel.tripforge.itinerary.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.itinerary.trip.ItemType;
import travel.tripforge.itinerary.trip.TripNotFoundException;
import travel.tripforge.itinerary.trip.TripQueryService;
import travel.tripforge.itinerary.trip.TripStatus;
import travel.tripforge.itinerary.trip.TripView;

@WebMvcTest(TripController.class)
class TripControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    TripQueryService service;

    private static TripView view(String status) {
        return new TripView("b-1", "cust-1", TripStatus.CONFIRMED,
                List.of(new TripView.ItemView(ItemType.FLIGHT, "FL-1", "LHR-JFK", null, null,
                        new BigDecimal("100.00"), "USD", status)),
                new BigDecimal("100.00"), "USD", Instant.parse("2026-03-01T10:00:00Z"), null);
    }

    @Test
    void listsACustomersTrips() throws Exception {
        when(service.list(eq("cust-1"), anyInt(), any()))
                .thenReturn(new PageImpl<>(List.of(view(null)), PageRequest.of(0, 20), 1));

        mvc.perform(get("/trips").param("customerId", "cust-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trips[0].id").value("b-1"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void customerIdIsRequired() throws Exception {
        mvc.perform(get("/trips")).andExpect(status().isBadRequest());
    }

    @Test
    void getsATripWithItemStatus() throws Exception {
        when(service.get("b-1")).thenReturn(view("ON_TIME"));

        mvc.perform(get("/trips/b-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].currentStatus").value("ON_TIME"))
                .andExpect(jsonPath("$.items[0].type").value("FLIGHT"));
    }

    @Test
    void unknownTripIs404() throws Exception {
        when(service.get("x")).thenThrow(new TripNotFoundException("x"));

        mvc.perform(get("/trips/x")).andExpect(status().isNotFound());
    }
}
