package de.dhbw.se2.menumatch.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Diet type of a dish (Fachklasse Ernaehrungsart). */
public enum Ernaehrungsart {
    VEGAN,
    VEGETARISCH,
    NICHT_VEGETARISCH;

    /**
     * Filter rule from chapter 7.3: "vegetarisch" also includes vegan dishes,
     * "vegan" only vegan and "nicht vegetarisch" only non vegetarian dishes.
     */
    public boolean erfuelltFilter(Ernaehrungsart filter) {
        if (filter == null) {
            return true;
        }
        return switch (filter) {
            case VEGAN -> this == VEGAN;
            case VEGETARISCH -> this == VEGETARISCH || this == VEGAN;
            case NICHT_VEGETARISCH -> this == NICHT_VEGETARISCH;
        };
    }

    @JsonValue
    public String code() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Ernaehrungsart vonCode(String code) {
        return Ernaehrungsart.valueOf(code.trim().toUpperCase().replace(' ', '_'));
    }
}
