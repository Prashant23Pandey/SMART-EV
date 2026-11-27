package com.smartev.service;

import com.smartev.exception.InvalidBookingException;
import com.smartev.model.Booking;
import com.smartev.model.ChargingSession;
import com.smartev.model.Payment;
import com.smartev.model.PaymentFactory;
import com.smartev.model.PaymentMethod;
import com.smartev.model.PaymentStatus;
import com.smartev.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Simulated payment processing.
 *
 * Abstraction + Polymorphism in action: this service only knows the abstract
 * {@link Payment} type. {@link PaymentFactory} returns the correct subclass and
 * we call {@code process()} — the concrete behaviour (UPI/CARD/WALLET/CASH) is
 * decided at runtime, not with if/else here.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingService bookingService;
    private final SessionService sessionService;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingService bookingService,
                          SessionService sessionService) {
        this.paymentRepository = paymentRepository;
        this.bookingService = bookingService;
        this.sessionService = sessionService;
    }

    /**
     * Pay for a completed session. The amount is the session's calculated cost.
     * Returns the confirmation message produced polymorphically by the subclass.
     */
    public String pay(int userId, int bookingId, PaymentMethod method) {
        Booking booking = bookingService.findById(bookingId);
        if (booking.getUserId() != userId) throw new InvalidBookingException("This booking belongs to another user.");

        ChargingSession session = sessionService.findByBooking(bookingId);
        if (session == null || session.getSessionStatus() != com.smartev.model.SessionStatus.COMPLETED) {
            throw new InvalidBookingException("You can only pay after the charging session is completed.");
        }
        if (paymentRepository.findByBooking(bookingId)
                .filter(p -> p.getPaymentStatus() == PaymentStatus.SUCCESS).isPresent()) {
            throw new InvalidBookingException("This booking has already been paid.");
        }

        double amount = session.getTotalCost();
        Payment payment = PaymentFactory.create(method, bookingId, amount); // runtime type
        String message = payment.process();                                 // polymorphic call
        paymentRepository.save(payment);
        return message;
    }

    public Optional<Payment> findByBooking(int bookingId) {
        return paymentRepository.findByBooking(bookingId);
    }

    public List<Payment> findAll() {
        return paymentRepository.findAll();
    }

    public double totalRevenue() {
        return paymentRepository.sumSuccessAmount();
    }

    public double todaysRevenue() {
        return paymentRepository.sumTodaySuccess();
    }

    /** Admin: confirm a pending (cash) payment. */
    public void confirm(int paymentId) {
        paymentRepository.updateStatus(paymentId, PaymentStatus.SUCCESS);
    }
}
