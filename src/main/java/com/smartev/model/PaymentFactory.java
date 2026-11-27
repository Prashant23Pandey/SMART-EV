package com.smartev.model;

/**
 * Factory that creates the correct {@link Payment} subclass for a chosen method.
 * The service then calls {@code process()} polymorphically without knowing the
 * concrete type — a clean example of abstraction + polymorphism.
 */
public final class PaymentFactory {

    private PaymentFactory() {
    }

    public static Payment create(PaymentMethod method, int bookingId, double amount) {
        return switch (method) {
            case UPI -> new UpiPayment(bookingId, amount);
            case CARD -> new CardPayment(bookingId, amount);
            case WALLET -> new WalletPayment(bookingId, amount);
            case CASH -> new CashPayment(bookingId, amount);
        };
    }
}
