package com.smartev.exception;

/** Thrown when a booking request fails validation (bad time, conflicts, etc.). */
public class InvalidBookingException extends RuntimeException {
    public InvalidBookingException(String message) { super(message); }
}
