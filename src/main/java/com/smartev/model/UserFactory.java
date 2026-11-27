package com.smartev.model;

/**
 * Factory that creates the correct {@link User} subclass from a stored role.
 * This is how a single DB row becomes an Admin or EVUser object (polymorphism).
 */
public final class UserFactory {

    private UserFactory() {
    }

    public static User create(Role role) {
        return role == Role.ADMIN ? new Admin() : new EVUser();
    }
}
