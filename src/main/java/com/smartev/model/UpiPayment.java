package com.smartev.model;

/** Simulated UPI payment (polymorphic implementation of {@link Payment}). */
public class UpiPayment extends Payment {

    public UpiPayment() { setPaymentMethod(PaymentMethod.UPI); }

    public UpiPayment(int bookingId, double amount) {
        super(bookingId, amount);
        setPaymentMethod(PaymentMethod.UPI);
    }

    @Override
    public String process() {
        setReference(generateReference("UPI"));
        setPaymentStatus(PaymentStatus.SUCCESS);
        return "UPI payment of Rs." + getAmount() + " successful. Ref: " + getReference();
    }
}
