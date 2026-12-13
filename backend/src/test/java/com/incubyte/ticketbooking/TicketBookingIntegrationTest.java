package com.incubyte.ticketbooking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incubyte.ticketbooking.booking.Booking;
import com.incubyte.ticketbooking.booking.BookingRepository;
import com.incubyte.ticketbooking.booking.BookingStatus;
import com.incubyte.ticketbooking.event.Event;
import com.incubyte.ticketbooking.event.EventRepository;
import com.incubyte.ticketbooking.user.Role;
import com.incubyte.ticketbooking.user.User;
import com.incubyte.ticketbooking.user.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class TicketBookingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDatabase() {
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldCompleteFullLifecycleFromRegistrationToBookingAndCancellation() throws Exception {
        // 1. Register customer (always USER role)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "alice@example.com",
                                    "password": "Password@123"
                                }
                                """))
                .andExpect(status().isOk());

        User alice = userRepository.findByEmail("alice@example.com").orElseThrow();
        assertEquals(Role.USER, alice.getRole());

        // 2. Login as customer and obtain JWT
        String userToken = loginAndGetToken("alice@example.com", "Password@123");

        // 3. Seed an admin and obtain ADMIN JWT
        createAdminUser("admin@example.com", "AdminPass@123");
        String adminToken = loginAndGetToken("admin@example.com", "AdminPass@123");

        // 4. Create event as ADMIN
        MvcResult createResult = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-LIVE-01",
                                    "name": "Symphony Live",
                                    "venue": "Pune Hall",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-06-15T19:00:00",
                                    "ticketPrice": 500.00,
                                    "seatsAvailable": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seatsAvailable").value(10))
                .andReturn();

        Long eventId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // 5. Public listing & search
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventCode").value("EVT-LIVE-01"));

        mockMvc.perform(get("/api/events/search")
                        .param("name", "Symphony")
                        .param("venue", "Pune")
                        .param("minPrice", "400")
                        .param("maxPrice", "600"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(eventId));

        // 6. Book 3 tickets as authenticated USER
        MvcResult bookResult = mockMvc.perform(post("/api/events/" + eventId + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 3
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketCount").value(3))
                .andExpect(jsonPath("$.ticketPriceAtBooking").value(500.00))
                .andExpect(jsonPath("$.totalPrice").value(1500.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();

        Long bookingId = objectMapper.readTree(bookResult.getResponse().getContentAsString()).get("bookingId").asLong();

        assertEquals(7, eventRepository.findById(eventId).orElseThrow().getSeatsAvailable());

        // 7. Update event price as ADMIN and confirm existing booking keeps price snapshot
        mockMvc.perform(put("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-LIVE-01",
                                    "name": "Symphony Live",
                                    "venue": "Pune Hall",
                                    "category": "CONCERT",
                                    "eventDateTime": "2027-06-15T19:00:00",
                                    "ticketPrice": 800.00,
                                    "seatsAvailable": 7
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookingId").value(bookingId))
                .andExpect(jsonPath("$[0].ticketPriceAtBooking").value(500.00))
                .andExpect(jsonPath("$[0].totalPrice").value(1500.00));

        // 8. Cancel booking and verify seats restored in PostgreSQL
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(10, eventRepository.findById(eventId).orElseThrow().getSeatsAvailable());
        Booking cancelled = bookingRepository.findById(bookingId).orElseThrow();
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());

        // 9. Second cancellation must be rejected and seats must stay at 10
        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isConflict());

        assertEquals(10, eventRepository.findById(eventId).orElseThrow().getSeatsAvailable());
    }

    @Test
    void shouldRejectBookingWithInsufficientSeatsAndKeepDatabaseUnchanged() throws Exception {
        User user = createRegularUser("buyer@example.com", "Password@123");
        String userToken = loginAndGetToken(user.getEmail(), "Password@123");
        Event event = createUpcomingEvent("EVT-LOW", 4);

        mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 6
                                }
                                """))
                .andExpect(status().isConflict());

        assertEquals(4, eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable());
        assertEquals(0, bookingRepository.count());
    }

    @Test
    void shouldRejectUnauthorizedBookingCancellationByAnotherUser() throws Exception {
        User owner = createRegularUser("owner@example.com", "Password@123");
        User attacker = createRegularUser("other@example.com", "Password@123");
        String ownerToken = loginAndGetToken(owner.getEmail(), "Password@123");
        String attackerToken = loginAndGetToken(attacker.getEmail(), "Password@123");

        Event event = createUpcomingEvent("EVT-IDOR", 10);

        MvcResult bookResult = mockMvc.perform(post("/api/events/" + event.getId() + "/book")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 2
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Long bookingId = objectMapper.readTree(bookResult.getResponse().getContentAsString()).get("bookingId").asLong();

        mockMvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + attackerToken))
                .andExpect(status().isForbidden());

        assertEquals(BookingStatus.CONFIRMED, bookingRepository.findById(bookingId).orElseThrow().getStatus());
        assertEquals(8, eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable());
    }

    @Test
    void shouldRejectEventDeletionWhenBookingsExistAndAllowWhenEmpty() throws Exception {
        User admin = createAdminUser("admin@example.com", "AdminPass@123");
        User buyer = createRegularUser("buyer@example.com", "Password@123");
        String adminToken = loginAndGetToken(admin.getEmail(), "AdminPass@123");
        String buyerToken = loginAndGetToken(buyer.getEmail(), "Password@123");

        Event bookedEvent = createUpcomingEvent("EVT-BOOKED", 10);
        Event emptyEvent = createUpcomingEvent("EVT-EMPTY", 10);

        mockMvc.perform(post("/api/events/" + bookedEvent.getId() + "/book")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 1
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/events/" + bookedEvent.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
        assertTrue(eventRepository.existsById(bookedEvent.getId()));

        mockMvc.perform(delete("/api/events/" + emptyEvent.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        assertFalse(eventRepository.existsById(emptyEvent.getId()));
    }

    @Test
    void shouldEnforceRoleAuthorizationAndRejectInvalidOrExpiredJwt() throws Exception {
        User regularUser = createRegularUser("user@example.com", "Password@123");
        User adminUser = createAdminUser("admin@example.com", "AdminPass@123");
        String userToken = loginAndGetToken(regularUser.getEmail(), "Password@123");
        String adminToken = loginAndGetToken(adminUser.getEmail(), "AdminPass@123");

        Event event = createUpcomingEvent("EVT-SEC", 15);

        // USER cannot access admin endpoints
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-NEW",
                                    "name": "Unauthorized Event",
                                    "venue": "Delhi",
                                    "category": "TECH",
                                    "eventDateTime": "2027-08-10T10:00:00",
                                    "ticketPrice": 100.00,
                                    "seatsAvailable": 20
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/events/" + event.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventCode": "EVT-SEC",
                                    "name": "Modified",
                                    "venue": "Delhi",
                                    "category": "TECH",
                                    "eventDateTime": "2027-08-10T10:00:00",
                                    "ticketPrice": 100.00,
                                    "seatsAvailable": 15
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 5
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/events/" + event.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // ADMIN can add seats
        mockMvc.perform(post("/api/events/" + event.getId() + "/add-seats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(20));

        // Invalid token -> 401
        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer tampered.invalid.jwt"))
                .andExpect(status().isUnauthorized());

        // Expired token -> 401
        String expiredToken = Jwts.builder()
                .subject(regularUser.getId().toString())
                .claim("role", "USER")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)), Jwts.SIG.HS256)
                .compact();

        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        // No token on protected route -> 401
        mockMvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized());
    }

    private User createRegularUser(String email, String rawPassword) {
        return userRepository.save(new User(email, passwordEncoder.encode(rawPassword), Role.USER));
    }

    private User createAdminUser(String email, String rawPassword) {
        return userRepository.save(new User(email, passwordEncoder.encode(rawPassword), Role.ADMIN));
    }

    private Event createUpcomingEvent(String code, int seats) {
        return eventRepository.save(new Event(
                code,
                "Event " + code,
                "Pune",
                "CONCERT",
                LocalDateTime.now().plusDays(14),
                new BigDecimal("500.00"),
                seats
        ));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "%s",
                                    "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
