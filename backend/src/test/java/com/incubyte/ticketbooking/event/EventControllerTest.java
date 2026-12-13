package com.incubyte.ticketbooking.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incubyte.ticketbooking.auth.JwtService;
import com.incubyte.ticketbooking.config.SecurityConfig;
import com.incubyte.ticketbooking.event.dto.CreateEventRequest;
import com.incubyte.ticketbooking.event.dto.EventResponse;
import com.incubyte.ticketbooking.event.dto.EventSearchCriteria;
import com.incubyte.ticketbooking.event.dto.UpdateEventRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EventController.class)
@Import(SecurityConfig.class)
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldAllowPublicAccessToUpcomingEvents() throws Exception {
        EventResponse event = sampleEvent(1L, "EVT-001", "Music Fest", 100);
        when(eventService.getAllUpcomingEvents()).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventCode").value("EVT-001"));
    }

    @Test
    void shouldAllowPublicAccessToSearchEvents() throws Exception {
        EventResponse event = sampleEvent(1L, "EVT-001", "Music Fest", 100);
        when(eventService.searchEvents(any(EventSearchCriteria.class))).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("name", "Music")
                        .param("venue", "Pune")
                        .param("category", "CONCERT")
                        .param("minPrice", "100")
                        .param("maxPrice", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Music Fest"));

        verify(eventService).searchEvents(any(EventSearchCriteria.class));
    }

    @Test
    void shouldAllowAdminToCreateEvent() throws Exception {
        mockAuthenticatedUser(1L, "ADMIN", "admin-token");
        EventResponse created = sampleEvent(1L, "EVT-001", "Music Fest", 100);
        when(eventService.createEvent(any(CreateEventRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-001",
                                    "name": "Music Fest",
                                    "venue": "Pune",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-02-15T18:00:00",
                                    "ticketPrice": 500.00,
                                    "seatsAvailable": 100
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventCode").value("EVT-001"));
    }

    @Test
    void shouldForbidRegularUserFromCreatingEvent() throws Exception {
        mockAuthenticatedUser(2L, "USER", "user-token");

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer user-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-001",
                                    "name": "Music Fest",
                                    "venue": "Pune",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-02-15T18:00:00",
                                    "ticketPrice": 500.00,
                                    "seatsAvailable": 100
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventService);
    }

    @Test
    void shouldReturnConflictWhenCreatingDuplicateEventCode() throws Exception {
        mockAuthenticatedUser(1L, "ADMIN", "admin-token");
        when(eventService.createEvent(any(CreateEventRequest.class)))
                .thenThrow(new EventCodeAlreadyExistsException("Event code already exists"));

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-001",
                                    "name": "Music Fest",
                                    "venue": "Pune",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-02-15T18:00:00",
                                    "ticketPrice": 500.00,
                                    "seatsAvailable": 100
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Event code already exists"));
    }

    @Test
    void shouldAllowAdminToUpdateEvent() throws Exception {
        mockAuthenticatedUser(1L, "ADMIN", "admin-token");
        EventResponse updated = sampleEvent(1L, "EVT-001", "Updated Fest", 80);
        when(eventService.updateEvent(eq(1L), any(UpdateEventRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/events/1")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-001",
                                    "name": "Updated Fest",
                                    "venue": "Mumbai",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-03-10T19:00:00",
                                    "ticketPrice": 600.00,
                                    "seatsAvailable": 80
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Fest"));
    }

    @Test
    void shouldForbidRegularUserFromUpdatingEvent() throws Exception {
        mockAuthenticatedUser(2L, "USER", "user-token");

        mockMvc.perform(put("/api/events/1")
                        .header("Authorization", "Bearer user-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-001",
                                    "name": "Updated Fest",
                                    "venue": "Mumbai",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-03-10T19:00:00",
                                    "ticketPrice": 600.00,
                                    "seatsAvailable": 80
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventService);
    }

    @Test
    void shouldAllowAdminToDeleteEvent() throws Exception {
        mockAuthenticatedUser(1L, "ADMIN", "admin-token");
        doNothing().when(eventService).deleteEvent(1L);

        mockMvc.perform(delete("/api/events/1")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isNoContent());

        verify(eventService).deleteEvent(1L);
    }

    @Test
    void shouldForbidRegularUserFromDeletingEvent() throws Exception {
        mockAuthenticatedUser(2L, "USER", "user-token");

        mockMvc.perform(delete("/api/events/1")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventService);
    }

    @Test
    void shouldAllowAdminToAddSeats() throws Exception {
        mockAuthenticatedUser(1L, "ADMIN", "admin-token");
        EventResponse updated = sampleEvent(1L, "EVT-001", "Music Fest", 125);
        when(eventService.addSeats(1L, 25)).thenReturn(updated);

        mockMvc.perform(post("/api/events/1/add-seats")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 25
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(125));
    }

    @Test
    void shouldForbidRegularUserFromAddingSeats() throws Exception {
        mockAuthenticatedUser(2L, "USER", "user-token");

        mockMvc.perform(post("/api/events/1/add-seats")
                        .header("Authorization", "Bearer user-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 25
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventService);
    }

    @Test
    void shouldReturnBadRequestWhenAddSeatsCountIsZero() throws Exception {
        mockAuthenticatedUser(1L, "ADMIN", "admin-token");

        mockMvc.perform(post("/api/events/1/add-seats")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    @Test
    void shouldAllowCorsPreflightFromReactDevOrigin() throws Exception {
        mockMvc.perform(options("/api/events")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    private void mockAuthenticatedUser(Long userId, String role, String token) {
        when(jwtService.extractUserId(token)).thenReturn(userId.toString());
        when(jwtService.extractRole(token)).thenReturn(role);
    }

    private EventResponse sampleEvent(Long id, String code, String name, int seats) {
        return new EventResponse(
                id,
                code,
                name,
                "Pune",
                "CONCERT",
                LocalDateTime.of(2027, 2, 15, 18, 0),
                new BigDecimal("500.00"),
                seats
        );
    }
}
