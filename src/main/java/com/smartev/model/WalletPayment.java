package com.smartev.model;

/** Simulated wallet payment (polymorphic implementation of {@link Payment}). */
public class WalletPayment extends Payment {

    public WalletPayment() { setPaymentMethod(PaymentMethod.WALLET); }

    public WalletPayment(int bookingId, double amount) {
        super(bookingId, amount);
        setPaymentMethod(PaymentMethod.WALLET);
    }

    @Override
    public String process() {
        setReference(generateReference("WLT"));
        setPaymentStatus(PaymentStatus.SUCCESS);
        return "Wallet debited Rs." + getAmount() + ". Ref: " + getReference();
    }
}
