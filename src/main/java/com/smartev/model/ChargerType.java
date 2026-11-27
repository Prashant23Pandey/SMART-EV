package com.smartev.model;

/** Physical charging technology of a charger. */
public enum ChargerType {
    AC,
    DC_FAST,
    DC_RAPID;

    /** Human friendly label used in the UI. */
    public String label() {
        return switch (this) {
            case AC -> "AC";
            case DC_FAST -> "DC Fast";
            case DC_RAPID -> "DC Rapid";
        };
    }
}
