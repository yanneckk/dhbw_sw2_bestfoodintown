package de.dhbw.se2.menumatch.domain;

import com.fasterxml.jackson.annotation.JsonValue;

/** End states of SF02 (UML Wegestatus). */
public enum Wegestatus {
    WEG_GEFUNDEN,
    KEIN_WEG_GEFUNDEN,
    RESTAURANT_NICHT_VERFUEGBAR,
    EINGABEDATEN_UNVOLLSTAENDIG;

    @JsonValue
    public String code() {
        return name().toLowerCase();
    }
}
