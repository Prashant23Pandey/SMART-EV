package com.smartev.exception;

/** Thrown when a low-level database/JDBC operation fails. */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String message) { super(message); }
    public DatabaseException(String message, Throwable cause) { super(message, cause); }
}
