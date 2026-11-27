package com.smartev.exception;

/** Thrown on failed login or unauthorised access. */
public class AuthenticationException extends RuntimeException {
    public AuthenticationException(String message) { super(message); }
}
