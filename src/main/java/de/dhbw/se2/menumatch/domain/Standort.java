package de.dhbw.se2.menumatch.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Point on the earth in decimal degrees (Fachklasse Standort).
 * Wrapper types are used so that missing values in a request can be detected.
 */
public record Standort(Double breite, Double laenge) {

    private static final double ERDRADIUS_METER = 6_371_008.8;

    /** Latitude -90..90 and longitude -180..180 must be present. */
    @JsonIgnore
    public boolean istGueltig() {
        return breite != null && laenge != null
                && breite >= -90 && breite <= 90
                && laenge >= -180 && laenge <= 180;
    }

    /** Great circle distance in metres (haversine), see UML operation distanz_berechnen. */
    public double distanzBerechnen(Standort ziel) {
        double phi1 = Math.toRadians(breite);
        double phi2 = Math.toRadians(ziel.breite);
        double deltaPhi = Math.toRadians(ziel.breite - breite);
        double deltaLambda = Math.toRadians(ziel.laenge - laenge);
        double a = Math.sin(deltaPhi / 2) * Math.sin(deltaPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2) * Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2);
        return 2 * ERDRADIUS_METER * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
