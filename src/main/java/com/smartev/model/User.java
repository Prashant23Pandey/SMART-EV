package com.smartev.model;

import java.time.LocalDateTime;

/**
 * Base class for every person who can log in.
 *
 * OOP concepts demonstrated here:
 *  - Encapsulation : all fields are private and exposed via getters/setters.
 *  - Inheritance    : {@link EVUser} and {@link Admin} extend this class.
 *  - Polymorphism   : {@link #dashboardRoute()} and {@link #describe()} are
 *                     overridden by each subclass, so the same call behaves
 *                     differently depending on the concrete object type.
 *  - Abstraction    : the class is abstract; you can never create a bare "User".
 */
public abstract class User {

    private int userId;
    private String name;
    private String email;
    private String password;      // stored as a BCrypt hash, never plain text
    private String phone;
    private Role role;
    private LocalDateTime registrationDate;

    protected User() {
    }

    protected User(String name, String email, String phone, Role role) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.registrationDate = LocalDateTime.now();
    }

    /** Polymorphic: each role points to its own dashboard. */
    public abstract String dashboardRoute();

    /** Polymorphic: short human description of the account type. */
    public abstract String describe();

    // ---- Encapsulation: getters & setters ----
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public LocalDateTime getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(LocalDateTime registrationDate) { this.registrationDate = registrationDate; }

    public boolean isAdmin() { return role == Role.ADMIN; }
}
