package de.dhbw.se2.menumatch.weg;

import java.util.List;

import de.dhbw.se2.menumatch.domain.Standort;

/**
 * Raw route data returned by the map service (UML Routendaten).
 * The map service does not know the restaurant, it only returns course, distance and duration.
 */
public record Routendaten(boolean gefunden, List<Standort> verlauf, Double distanzMeter, Double dauerMinuten,
                          String hinweis) {

    public static Routendaten nichtGefunden(String hinweis) {
        return new Routendaten(false, List.of(), null, null, hinweis);
    }
}
