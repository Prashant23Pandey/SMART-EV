package com.smartev.controller;

import com.smartev.config.AuthInterceptor;
import com.smartev.model.Charger;
import com.smartev.model.ChargingStation;
import com.smartev.model.User;
import com.smartev.repository.UserRepository;
import com.smartev.service.ChargerService;
import com.smartev.service.StationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StationService stationService;

    @Autowired
    private ChargerService chargerService;

    private MockHttpSession session;
    private ChargingStation station;
    private Charger charger;

    @BeforeEach
    public void setup() {
        User user = userRepository.findByEmail("rahul@smartev.com").orElseThrow();
        session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.SESSION_USER, user);

        List<ChargingStation> stations = stationService.findAll();
        station = stations.get(0);
        List<Charger> chargers = chargerService.findByStation(station.getStationId());
        charger = chargers.get(0);
    }

    @Test
    public void testGetBookPage() throws Exception {
        mockMvc.perform(get("/user/book")
                        .session(session)
                        .param("stationId", String.valueOf(station.getStationId()))
                        .param("chargerId", String.valueOf(charger.getChargerId())))
                .andExpect(status().isOk())
                .andExpect(view().name("user/book"))
                .andExpect(model().attributeExists("stations"))
                .andExpect(model().attributeExists("chargers"))
                .andExpect(model().attributeExists("slots"));
    }

    @Test
    public void testGetChargersApi() throws Exception {
        mockMvc.perform(get("/user/api/chargers")
                        .session(session)
                        .param("stationId", String.valueOf(station.getStationId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].chargerId", notNullValue()))
                .andExpect(jsonPath("$[0].chargerNumber", notNullValue()));
    }

    @Test
    public void testGetSlotsApi() throws Exception {
        String testDate = LocalDate.now().plusDays(10).toString();
        mockMvc.perform(get("/user/api/slots")
                        .session(session)
                        .param("chargerId", String.valueOf(charger.getChargerId()))
                        .param("date", testDate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].slotId", notNullValue()))
                .andExpect(jsonPath("$[0].startTime", notNullValue()))
                .andExpect(jsonPath("$[0].endTime", notNullValue()));
    }

    @Test
    public void testSubmitBookingFormFlow() throws Exception {
        String testDate = LocalDate.now().plusDays(12).toString();

        // 1. Fetch slots to get an available slotId
        String responseJson = mockMvc.perform(get("/user/api/slots")
                        .session(session)
                        .param("chargerId", String.valueOf(charger.getChargerId()))
                        .param("date", testDate))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Extract slotId using simple string parsing or json path
        int slotIdIndex = responseJson.indexOf("\"slotId\":");
        int commaIndex = responseJson.indexOf(",", slotIdIndex);
        String slotIdStr = responseJson.substring(slotIdIndex + 9, commaIndex).trim();

        // 2. Submit booking form
        mockMvc.perform(post("/user/book")
                        .session(session)
                        .param("stationId", String.valueOf(station.getStationId()))
                        .param("chargerId", String.valueOf(charger.getChargerId()))
                        .param("slotId", slotIdStr)
                        .param("date", testDate)
                        .param("startTime", "08:00")
                        .param("endTime", "09:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/bookings"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    public void testApiBookEndpoint() throws Exception {
        String testDate = LocalDate.now().plusDays(14).toString();

        String responseJson = mockMvc.perform(get("/user/api/slots")
                        .session(session)
                        .param("chargerId", String.valueOf(charger.getChargerId()))
                        .param("date", testDate))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        int slotIdIndex = responseJson.indexOf("\"slotId\":");
        int commaIndex = responseJson.indexOf(",", slotIdIndex);
        String slotIdStr = responseJson.substring(slotIdIndex + 9, commaIndex).trim();

        mockMvc.perform(post("/user/api/book")
                        .session(session)
                        .param("chargerId", String.valueOf(charger.getChargerId()))
                        .param("slotId", slotIdStr)
                        .param("date", testDate)
                        .param("startTime", "08:00")
                        .param("endTime", "09:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.bookingId", notNullValue()));
    }
}
