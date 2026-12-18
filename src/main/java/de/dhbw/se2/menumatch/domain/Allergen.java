package de.dhbw.se2.menumatch.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** The 14 main allergens according to LMIV (Regulation (EU) No 1169/2011). */
public enum Allergen {
    GLUTEN("Glutenhaltige Getreide"),
    KREBSTIERE("Krebstiere"),
    EIER("Eier"),
    FISCHE("Fische"),
    ERDNUESSE("Erdnuesse"),
    SOJA("Sojabohnen"),
    MILCH("Milch"),
    SCHALENFRUECHTE("Schalenfruechte"),
    SELLERIE("Sellerie"),
    SENF("Senf"),
    SESAM("Sesamsamen"),
    SCHWEFELDIOXID_SULFITE("Schwefeldioxid und Sulfite"),
    LUPINEN("Lupinen"),
    WEICHTIERE("Weichtiere");

    private final String bezeichnung;

    Allergen(String bezeichnung) {
        this.bezeichnung = bezeichnung;
    }

    public String getBezeichnung() {
        return bezeichnung;
    }

    @JsonValue
    public String code() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Allergen vonCode(String code) {
        return Allergen.valueOf(code.trim().toUpperCase());
    }
}
