package de.dhbw.se2.menumatch.weg;

import java.util.List;

import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Wegart;
import de.dhbw.se2.menumatch.domain.Wegestatus;

/** Result of operation ermittle_weg (UML Wegeergebnis). */
public record Wegeergebnis(Wegestatus status, Weg weg, String hinweis) {

    public static Wegeergebnis ohneWeg(Wegestatus status, String hinweis) {
        return new Wegeergebnis(status, null, hinweis);
    }

    /**
     * Route to the selected restaurant (Fachklasse Weg).
     * The ordered course ends at the location of the restaurant.
     */
    public record Weg(Wegart wegart, List<Standort> verlauf, long distanzMeter, long dauerMinuten) {
    }
}
