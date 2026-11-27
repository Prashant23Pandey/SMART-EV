package com.smartev.exception;

/** Thrown when the requested charger cannot be used (occupied/offline/etc.). */
public class ChargerUnavailableException extends RuntimeException {
    public ChargerUnavailableException(String message) { super(message); }
}
