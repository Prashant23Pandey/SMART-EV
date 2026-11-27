package com.smartev.controller;

import com.smartev.config.AuthInterceptor;
import com.smartev.model.User;
import com.smartev.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Handles registration, login and logout using session-based authentication. */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginForm(HttpSession session, @RequestParam(required = false) String redirect, Model model) {
        if (session.getAttribute(AuthInterceptor.SESSION_USER) != null) {
            User u = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
            return "redirect:" + u.dashboardRoute();
        }
        model.addAttribute("redirect", redirect);
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String email,
                          @RequestParam String password,
                          @RequestParam(required = false) String redirect,
                          HttpSession session, Model model) {
        try {
            User user = userService.login(email, password);
            session.setAttribute(AuthInterceptor.SESSION_USER, user);   // store in session
            if (redirect != null && !redirect.isBlank()) {
                return "redirect:" + redirect;
            }
            return "redirect:" + user.dashboardRoute();   // polymorphic route by role
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("email", email);
            return "login";
        }
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String doRegister(@RequestParam String name,
                             @RequestParam String email,
                             @RequestParam String password,
                             @RequestParam(required = false) String phone,
                             HttpSession session, Model model) {
        try {
            User user = userService.register(name, email, password, phone);
            session.setAttribute(AuthInterceptor.SESSION_USER, user);
            return "redirect:" + user.dashboardRoute();
        } catch (RuntimeException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("phone", phone);
            return "register";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout=true";
    }
}
