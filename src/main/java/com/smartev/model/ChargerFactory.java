package com.smartev.model;

/**
 * Factory that creates the correct {@link Charger} subclass from a charger type.
 */
public final class ChargerFactory {

    private ChargerFactory() {
    }

    public static Charger create(ChargerType type) {
        return switch (type) {
            case AC -> new ACCharger();
            case DC_FAST, DC_RAPID -> new DCCharger();
        };
    }
}
