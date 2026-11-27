package com.smartev.exception;

/** Thrown when a referenced user cannot be found. */
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) { super(message); }
}
