package com.smartev.service;

import com.smartev.exception.AuthenticationException;
import com.smartev.exception.UserNotFoundException;
import com.smartev.model.Admin;
import com.smartev.model.EVUser;
import com.smartev.model.Role;
import com.smartev.model.User;
import com.smartev.repository.UserRepository;
import com.smartev.util.PasswordUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Business logic for accounts: registration, login and profile updates.
 * Passwords are hashed here so repositories/controllers never see plain text.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Register a new EV owner. Throws if the email is already taken. */
    public User register(String name, String email, String rawPassword, String phone) {
        email = email == null ? "" : email.trim().toLowerCase();
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("Enter a valid email address.");
        if (rawPassword == null || rawPassword.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
        if (userRepository.emailExists(email)) throw new IllegalArgumentException("An account with this email already exists.");

        User user = new EVUser(name.trim(), email, phone);   // Inheritance: EVUser is-a User
        user.setPassword(PasswordUtil.hash(rawPassword));     // never store plain text
        user.setRegistrationDate(LocalDateTime.now());
        userRepository.save(user);
        return user;
    }

    /**
     * Authenticate and return the concrete User subclass (Admin or EVUser).
     * Polymorphism: the returned object's dashboardRoute()/describe() depend on role.
     */
    public User login(String email, String rawPassword) {
        if (email == null || rawPassword == null) {
            throw new AuthenticationException("Email and password are required.");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new AuthenticationException("Invalid email or password."));
        if (!PasswordUtil.matches(rawPassword, user.getPassword())) {
            throw new AuthenticationException("Invalid email or password.");
        }
        return user;
    }

    public User getById(int userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found (id=" + userId + ")."));
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public int countUsers() {
        return userRepository.countAll();
    }

    /** Update profile; if newPassword is provided it is re-hashed. */
    public void updateProfile(int userId, String name, String phone, String newPassword) {
        User user = getById(userId);
        user.setName(name);
        user.setPhone(phone);
        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
            user.setPassword(PasswordUtil.hash(newPassword));
        }
        userRepository.update(user);
    }

    public void delete(int userId) {
        userRepository.deleteById(userId);
    }

    /** Used by the seeder to create an admin directly. */
    public User createAdmin(String name, String email, String rawPassword, String phone) {
        User admin = new Admin(name, email, phone);
        admin.setRole(Role.ADMIN);
        admin.setPassword(PasswordUtil.hash(rawPassword));
        admin.setRegistrationDate(LocalDateTime.now());
        userRepository.save(admin);
        return admin;
    }
}
