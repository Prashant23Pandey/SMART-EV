package com.smartev.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Session-based authentication guard.
 *
 * If no user is stored in the HttpSession, the request is redirected to /login
 * with the originally requested URL remembered (so we can return after login).
 * Kept deliberately simple and easy to explain (no Spring Security filter chain).
 */
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_USER = "loggedInUser";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        Object user = (session == null) ? null : session.getAttribute(SESSION_USER);
        if (user != null) {
            return true;
        }
        String target = request.getRequestURI();
        String query = request.getQueryString();
        if (query != null) target += "?" + query;
        response.sendRedirect(request.getContextPath() + "/login?redirect=" + java.net.URLEncoder.encode(target, "UTF-8"));
        return false;
    }
}
