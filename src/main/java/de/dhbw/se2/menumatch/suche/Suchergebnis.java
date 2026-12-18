package de.dhbw.se2.menumatch.suche;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;
import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Suchstatus;

/**
 * Result of operation suche_essensangebote (UML Suchergebnis).
 * The status tells the Basis-App unambiguously which end state of SF01 was reached.
 */
public record Suchergebnis(Suchstatus status, List<Treffer> treffer, String hinweis) {

    public static Suchergebnis ohneTreffer(Suchstatus status, String hinweis) {
        return new Suchergebnis(status, List.of(), hinweis);
    }

    /** One restaurant in the field of view with at least one matching dish (UML Treffer). */
    public record Treffer(
            RestaurantInfo restaurant,
            long entfernungMeter,
            int richtungGrad,
            List<PassendesAngebot> essensangebote) {
    }

    /** Key data of a restaurant; the identifier is the hook for table reservations (stage 2). */
    public record RestaurantInfo(
            UUID kennung,
            String name,
            String adresse,
            Standort standort,
            String oeffnungszeiten) {
    }

    /** A dish that matches the filter, including hints for missing price or allergen data. */
    public record PassendesAngebot(
            String bezeichnung,
            String beschreibung,
            BigDecimal preis,
            Ernaehrungsart ernaehrungsart,
            Set<Allergen> allergene,
            boolean allergenangabeVollstaendig,
            Set<String> merkmale,
            List<String> hinweise) {
    }
}
