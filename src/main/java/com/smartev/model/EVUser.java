package com.smartev.model;

/**
 * A regular EV owner.
 * Inheritance: extends {@link User}. Polymorphism: overrides the abstract methods.
 */
public class EVUser extends User {

    public EVUser() {
        setRole(Role.USER);
    }

    public EVUser(String name, String email, String phone) {
        super(name, email, phone, Role.USER);
    }

    @Override
    public String dashboardRoute() {
        return "/user/dashboard";
    }

    @Override
    public String describe() {
        return "EV Owner";
    }
}
