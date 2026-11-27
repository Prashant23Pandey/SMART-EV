package com.smartev.exception;

/** Thrown when the chosen slot is already booked by someone else. */
public class SlotAlreadyBookedException extends RuntimeException {
    public SlotAlreadyBookedException(String message) { super(message); }
}
