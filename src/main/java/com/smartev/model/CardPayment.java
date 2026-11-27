package com.smartev.model;

/** Simulated card payment (polymorphic implementation of {@link Payment}). */
public class CardPayment extends Payment {

    public CardPayment() { setPaymentMethod(PaymentMethod.CARD); }

    public CardPayment(int bookingId, double amount) {
        super(bookingId, amount);
        setPaymentMethod(PaymentMethod.CARD);
    }

    @Override
    public String process() {
        setReference(generateReference("CARD"));
        setPaymentStatus(PaymentStatus.SUCCESS);
        return "Card payment of Rs." + getAmount() + " authorised. Ref: " + getReference();
    }
}
