package com.smartev.model;

/**
 * A station operator / administrator.
 * Inheritance: extends {@link User}. Polymorphism: overrides the abstract methods.
 */
public class Admin extends User {

    public Admin() {
        setRole(Role.ADMIN);
    }

    public Admin(String name, String email, String phone) {
        super(name, email, phone, Role.ADMIN);
    }

    @Override
    public String dashboardRoute() {
        return "/admin/dashboard";
    }

    @Override
    public String describe() {
        return "Station Operator";
    }
}
