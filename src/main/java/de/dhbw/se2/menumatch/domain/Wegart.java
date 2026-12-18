package de.dhbw.se2.menumatch.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Route type (Fachklasse Wegart). Maps to a GraphHopper routing profile. */
public enum Wegart {
    LAUFWEG("foot"),
    FAHRWEG("car");

    private final String graphHopperProfil;

    Wegart(String graphHopperProfil) {
        this.graphHopperProfil = graphHopperProfil;
    }

    public String graphHopperProfil() {
        return graphHopperProfil;
    }

    @JsonValue
    public String code() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Wegart vonCode(String code) {
        return Wegart.valueOf(code.trim().toUpperCase());
    }
}
