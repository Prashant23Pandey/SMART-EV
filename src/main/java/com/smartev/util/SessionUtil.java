package com.smartev.util;

import com.smartev.config.AuthInterceptor;
import com.smartev.model.User;
import jakarta.servlet.http.HttpSession;

/** Helper for reading the logged-in user from the HTTP session. */
public final class SessionUtil {

    private SessionUtil() {
    }

    public static User currentUser(HttpSession session) {
        Object obj = session.getAttribute(AuthInterceptor.SESSION_USER);
        return (obj instanceof User u) ? u : null;
    }

    public static int currentUserId(HttpSession session) {
        User u = currentUser(session);
        return u == null ? -1 : u.getUserId();
    }
}
