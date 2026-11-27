package com.smartev.model;

/**
 * Simulated cash payment. Cash is collected at the station, so it is recorded
 * as PENDING until confirmed (a different behaviour than the other methods,
 * which shows polymorphism in action).
 */
public class CashPayment extends Payment {

    public CashPayment() { setPaymentMethod(PaymentMethod.CASH); }

    public CashPayment(int bookingId, double amount) {
        super(bookingId, amount);
        setPaymentMethod(PaymentMethod.CASH);
    }

    @Override
    public String process() {
        setReference(generateReference("CASH"));
        setPaymentStatus(PaymentStatus.PENDING);
        return "Cash payment of Rs." + getAmount() + " marked PENDING (pay at station). Ref: " + getReference();
    }
}
