package com.smartev.service;

import com.smartev.exception.InvalidBookingException;
import com.smartev.exception.SlotAlreadyBookedException;
import com.smartev.model.Booking;
import com.smartev.model.BookingStatus;
import com.smartev.model.Charger;
import com.smartev.model.ChargingSlot;
import com.smartev.model.ChargingStation;
import com.smartev.model.User;
import com.smartev.repository.SlotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class BookingServiceTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private SlotService slotService;

    @Autowired
    private SlotRepository slotRepository;

    @Autowired
    private StationService stationService;

    @Autowired
    private ChargerService chargerService;

    @Autowired
    private UserService userService;

    @Autowired
    private com.smartev.repository.UserRepository userRepository;

    private User testUser1;
    private User testUser2;
    private ChargingStation testStation;
    private Charger testCharger;
    private LocalDate testDate;

    @BeforeEach
    public void setup() {
        // Ensure test users exist
        testUser1 = userRepository.findByEmail("rahul@smartev.com").orElse(null);
        if (testUser1 == null) {
            testUser1 = userService.register("Test User 1", "test1@test.com", "pass123", "9999999991");
        }
        testUser2 = userRepository.findByEmail("priya@smartev.com").orElse(null);
        if (testUser2 == null) {
            testUser2 = userService.register("Test User 2", "test2@test.com", "pass123", "9999999992");
        }

        List<ChargingStation> stations = stationService.findAll();
        assertFalse(stations.isEmpty(), "Stations should be seeded");
        testStation = stations.get(0);

        List<Charger> chargers = chargerService.findByStation(testStation.getStationId());
        testCharger = chargers.stream().filter(Charger::isAvailable).findFirst().orElse(chargers.get(0));

        testDate = LocalDate.now().plusDays(2);
    }

    @Test
    public void testSuccessfulBookingBySlotId() {
        List<ChargingSlot> slots = slotService.slotsFor(testCharger.getChargerId(), testStation.getStationId(),
                testDate, testStation.getOpeningTime(), testStation.getClosingTime());
        assertFalse(slots.isEmpty());

        ChargingSlot slotToBook = slots.stream().filter(s -> !s.isBooked()).findFirst().orElseThrow();

        Booking booking = bookingService.book(testUser1.getUserId(), 0, testCharger.getChargerId(),
                slotToBook.getSlotId(), slotToBook.getSlotDate(), slotToBook.getStartTime(), slotToBook.getEndTime());

        assertNotNull(booking);
        assertTrue(booking.getBookingId() > 0);
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        ChargingSlot refreshedSlot = slotService.findById(slotToBook.getSlotId());
        assertTrue(refreshedSlot.isBooked(), "Slot must be marked booked in DB after successful booking");
    }

    @Test
    public void testOverlappingBookingThrowsException() {
        List<ChargingSlot> slots = slotService.slotsFor(testCharger.getChargerId(), testStation.getStationId(),
                testDate, testStation.getOpeningTime(), testStation.getClosingTime());
        ChargingSlot slotToBook = slots.stream().filter(s -> !s.isBooked()).findFirst().orElseThrow();

        // First booking succeeds
        bookingService.book(testUser1.getUserId(), 0, testCharger.getChargerId(),
                slotToBook.getSlotId(), slotToBook.getSlotDate(), slotToBook.getStartTime(), slotToBook.getEndTime());

        // Attempting to book the same slot again should fail with SlotAlreadyBookedException
        assertThrows(SlotAlreadyBookedException.class, () -> {
            bookingService.book(testUser2.getUserId(), 0, testCharger.getChargerId(),
                    slotToBook.getSlotId(), slotToBook.getSlotDate(), slotToBook.getStartTime(), slotToBook.getEndTime());
        });
    }

    @Test
    public void testConcurrentBookingRaceCondition() throws InterruptedException {
        LocalDate concurrencyDate = LocalDate.now().plusDays(3);
        List<ChargingSlot> slots = slotService.slotsFor(testCharger.getChargerId(), testStation.getStationId(),
                concurrencyDate, testStation.getOpeningTime(), testStation.getClosingTime());
        ChargingSlot targetSlot = slots.stream().filter(s -> !s.isBooked()).findFirst().orElseThrow();

        int numberOfThreads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger slotAlreadyBookedFailures = new AtomicInteger(0);

        for (int i = 0; i < numberOfThreads; i++) {
            final int userId = (i % 2 == 0) ? testUser1.getUserId() : testUser2.getUserId();
            executor.submit(() -> {
                try {
                    startLatch.await(); // wait for simultaneous trigger
                    bookingService.book(userId, 0, testCharger.getChargerId(), targetSlot.getSlotId(),
                            targetSlot.getSlotDate(), targetSlot.getStartTime(), targetSlot.getEndTime());
                    successes.incrementAndGet();
                } catch (SlotAlreadyBookedException ex) {
                    slotAlreadyBookedFailures.incrementAndGet();
                } catch (Exception ex) {
                    ex.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        // Fire both threads simultaneously
        startLatch.countDown();
        doneLatch.await();
        executor.shutdown();

        assertEquals(1, successes.get(), "Exactly one user should succeed in booking the slot");
        assertEquals(1, slotAlreadyBookedFailures.get(), "The other concurrent user should receive SlotAlreadyBookedException");

        ChargingSlot slotAfter = slotService.findById(targetSlot.getSlotId());
        assertTrue(slotAfter.isBooked());
    }

    @Test
    public void testBookingCancellationReleasesSlot() {
        LocalDate cancelDate = LocalDate.now().plusDays(4);
        List<ChargingSlot> slots = slotService.slotsFor(testCharger.getChargerId(), testStation.getStationId(),
                cancelDate, testStation.getOpeningTime(), testStation.getClosingTime());
        ChargingSlot slot = slots.stream().filter(s -> !s.isBooked()).findFirst().orElseThrow();

        Booking booking = bookingService.book(testUser1.getUserId(), 0, testCharger.getChargerId(),
                slot.getSlotId(), slot.getSlotDate(), slot.getStartTime(), slot.getEndTime());

        assertTrue(slotService.findById(slot.getSlotId()).isBooked());

        // Cancel
        bookingService.cancel(testUser1.getUserId(), booking.getBookingId());

        Booking refreshedBooking = bookingService.findById(booking.getBookingId());
        assertEquals(BookingStatus.CANCELLED, refreshedBooking.getStatus());

        ChargingSlot releasedSlot = slotService.findById(slot.getSlotId());
        assertFalse(releasedSlot.isBooked(), "Cancelled booking must release its slot back to available");
    }

    @Test
    public void testPastDateBookingFails() {
        LocalDate pastDate = LocalDate.now().minusDays(1);
        assertThrows(InvalidBookingException.class, () -> {
            bookingService.book(testUser1.getUserId(), 0, testCharger.getChargerId(),
                    null, pastDate, LocalTime.of(10, 0), LocalTime.of(11, 0));
        });
    }

    @Test
    public void testInvalidTimeWindowFails() {
        LocalDate futureDate = LocalDate.now().plusDays(5);
        assertThrows(InvalidBookingException.class, () -> {
            bookingService.book(testUser1.getUserId(), 0, testCharger.getChargerId(),
                    null, futureDate, LocalTime.of(12, 0), LocalTime.of(11, 0));
        });
    }
}
