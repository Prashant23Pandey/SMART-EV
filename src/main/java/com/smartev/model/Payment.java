package com.smartev.model;

import java.time.LocalDateTime;

/**
 * Base class for a simulated payment.
 *
 * OOP:
 *  - Abstraction  : {@code process()} is abstract — the base class does not know
 *                   HOW each method is paid.
 *  - Inheritance  : UpiPayment / CardPayment / WalletPayment / CashPayment.
 *  - Polymorphism : each subclass overrides {@code process()} with its own
 *                   simulated behaviour and receipt text.
 *
 * NOTE: This is a prototype. No real banking/gateway is contacted.
 */
public abstract class Payment {

    private int paymentId;
    private int bookingId;
    private double amount;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private LocalDateTime paymentDate;
    private String reference;   // simulated transaction id
    private String invoiceNumber;

    protected Payment() {
        this.paymentDate = LocalDateTime.now();
        this.invoiceNumber = "INV-" + System.currentTimeMillis();
    }

    protected Payment(int bookingId, double amount) {
        this.bookingId = bookingId;
        this.amount = amount;
        this.paymentDate = LocalDateTime.now();
        this.invoiceNumber = "INV-" + System.currentTimeMillis();
    }

    /**
     * Simulate paying. Implementations set {@code paymentStatus} and
     * {@code reference}, then return a human-readable confirmation message.
     */
    public abstract String process();

    /** Shared helper: build a fake transaction reference. */
    protected String generateReference(String prefix) {
        return prefix + "-" + System.currentTimeMillis();
    }

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int paymentId) { this.paymentId = paymentId; }

    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDateTime getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
}
