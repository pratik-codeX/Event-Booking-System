package com.incubyte.ticketbooking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.incubyte.ticketbooking.booking.BookingAlreadyCancelledException;
import com.incubyte.ticketbooking.booking.BookingRepository;
import com.incubyte.ticketbooking.booking.BookingService;
import com.incubyte.ticketbooking.booking.BookingStatus;
import com.incubyte.ticketbooking.booking.CancellationService;
import com.incubyte.ticketbooking.booking.InsufficientSeatsException;
import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import com.incubyte.ticketbooking.event.Event;
import com.incubyte.ticketbooking.event.EventRepository;
import com.incubyte.ticketbooking.user.Role;
import com.incubyte.ticketbooking.user.User;
import com.incubyte.ticketbooking.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BookingConcurrencyIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private CancellationService cancellationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @BeforeEach
    void cleanDatabase() {
        bookingRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldNeverOversellSeatsUnderConcurrentBookingRequests() throws Exception {
        int availableSeats = 5;
        int concurrentRequests = 12;

        Event event = eventRepository.save(new Event(
                "EVT-CONC-1",
                "High Demand Concert",
                "Mumbai",
                "CONCERT",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("1000.00"),
                availableSeats
        ));

        List<User> users = new ArrayList<>();
        for (int i = 0; i < concurrentRequests; i++) {
            users.add(userRepository.save(new User("user" + i + "@example.com", "hashed", Role.USER)));
        }

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch readyLatch = new CountDownLatch(concurrentRequests);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger insufficientCount = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (User user : users) {
            futures.add(executor.submit(() -> {
                readyLatch.countDown();
                startLatch.await(10, TimeUnit.SECONDS);
                try {
                    bookingService.bookTicket(event.getId(), 1, user.getId());
                    successCount.incrementAndGet();
                } catch (InsufficientSeatsException ex) {
                    insufficientCount.incrementAndGet();
                }
                return null;
            }));
        }

        readyLatch.await(10, TimeUnit.SECONDS);
        startLatch.countDown();

        for (Future<?> future : futures) {
            future.get(15, TimeUnit.SECONDS);
        }
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        assertEquals(availableSeats, successCount.get());
        assertEquals(concurrentRequests - availableSeats, insufficientCount.get());
        assertEquals(0, eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable());
        assertEquals(availableSeats, bookingRepository.count());
    }

    @Test
    void shouldRestoreSeatsExactlyOnceUnderConcurrentCancellations() throws Exception {
        User user = userRepository.save(new User("canceller@example.com", "hashed", Role.USER));
        Event event = eventRepository.save(new Event(
                "EVT-CONC-2",
                "Cancel Race Event",
                "Pune",
                "CONFERENCE",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                10
        ));

        BookingResponse created = bookingService.bookTicket(event.getId(), 3, user.getId());
        assertEquals(7, eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable());

        int concurrentAttempts = 6;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentAttempts);
        CountDownLatch readyLatch = new CountDownLatch(concurrentAttempts);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger alreadyCancelledCount = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < concurrentAttempts; i++) {
            futures.add(executor.submit(() -> {
                readyLatch.countDown();
                startLatch.await(10, TimeUnit.SECONDS);
                try {
                    cancellationService.cancelBooking(created.bookingId(), user.getId());
                    successCount.incrementAndGet();
                } catch (BookingAlreadyCancelledException ex) {
                    alreadyCancelledCount.incrementAndGet();
                }
                return null;
            }));
        }

        readyLatch.await(10, TimeUnit.SECONDS);
        startLatch.countDown();

        for (Future<?> future : futures) {
            future.get(15, TimeUnit.SECONDS);
        }
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        assertEquals(1, successCount.get());
        assertEquals(concurrentAttempts - 1, alreadyCancelledCount.get());
        assertEquals(10, eventRepository.findById(event.getId()).orElseThrow().getSeatsAvailable());
        assertEquals(BookingStatus.CANCELLED,
                bookingRepository.findById(created.bookingId()).orElseThrow().getStatus());
    }
}
