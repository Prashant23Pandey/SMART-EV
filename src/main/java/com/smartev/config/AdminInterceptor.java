package com.smartev.config;

import com.smartev.model.Role;
import com.smartev.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Restricts /admin/** to users whose role is ADMIN.
 * A logged-in non-admin gets redirected away (403-style handling).
 */
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        Object obj = (session == null) ? null : session.getAttribute(AuthInterceptor.SESSION_USER);
        if (obj instanceof User user && user.getRole() == Role.ADMIN) {
            return true;
        }
        response.sendRedirect(request.getContextPath() + "/access-denied");
        return false;
    }
}
