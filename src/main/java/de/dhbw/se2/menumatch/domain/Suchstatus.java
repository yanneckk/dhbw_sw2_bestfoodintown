package de.dhbw.se2.menumatch.domain;

import com.fasterxml.jackson.annotation.JsonValue;

/** End states of SF01 (UML Suchstatus). */
public enum Suchstatus {
    TREFFER_GEFUNDEN,
    KEINE_PASSENDEN_ANGEBOTE,
    KEINE_RESTAURANTS_IM_BLICKFELD,
    EINGABEDATEN_UNVOLLSTAENDIG;

    @JsonValue
    public String code() {
        return name().toLowerCase();
    }
}
