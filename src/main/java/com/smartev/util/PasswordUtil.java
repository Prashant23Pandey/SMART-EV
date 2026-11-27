package com.smartev.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Password hashing helper. We never store plain-text passwords.
 * BCrypt adds a random salt automatically, so the same password hashes
 * differently every time — that is expected and correct.
 */
public final class PasswordUtil {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordUtil() {
    }

    public static String hash(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String hashedPassword) {
        if (rawPassword == null || hashedPassword == null) return false;
        return ENCODER.matches(rawPassword, hashedPassword);
    }
}
