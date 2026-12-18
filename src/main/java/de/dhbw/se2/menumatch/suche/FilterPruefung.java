package de.dhbw.se2.menumatch.suche;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import de.dhbw.se2.menumatch.suche.GeoAbfrage.AngebotDaten;
import de.dhbw.se2.menumatch.suche.Suchergebnis.PassendesAngebot;

/**
 * Filter rules of chapter 7.3 (UML operation Suchfilter.filter_pruefen).
 * A dish matches if every criterion that is set is fulfilled. Missing prices and incomplete
 * allergen data do not exclude a dish on their own, they only lead to a hint.
 */
public final class FilterPruefung {

    public static final String HINWEIS_PREIS_FEHLT = "Preis nicht angegeben";
    public static final String HINWEIS_ALLERGENE_UNVOLLSTAENDIG =
            "Allergenangaben unvollstaendig - Gericht gilt nicht als allergenfrei";

    private FilterPruefung() {
    }

    /** Returns the matching dish including hints, or empty if a known exclusion criterion applies. */
    public static Optional<PassendesAngebot> pruefen(AngebotDaten angebot, SuchfilterDto filter) {
        if (!preisPasst(angebot.preis(), filter)) {
            return Optional.empty();
        }
        if (!angebot.ernaehrungsart().erfuelltFilter(filter.ernaehrungsart())) {
            return Optional.empty();
        }
        // A known allergen of the dish is one of the user's allergies
        if (!Collections.disjoint(angebot.allergene(), filter.allergien())) {
            return Optional.empty();
        }
        // A feature of the dish is disliked
        if (!Collections.disjoint(angebot.merkmale(), filter.abneigungen())) {
            return Optional.empty();
        }
        // If preferences are set, at least one must apply
        if (!filter.vorlieben().isEmpty() && Collections.disjoint(angebot.merkmale(), filter.vorlieben())) {
            return Optional.empty();
        }
        return Optional.of(new PassendesAngebot(
                angebot.bezeichnung(),
                angebot.beschreibung(),
                angebot.preis(),
                angebot.ernaehrungsart(),
                angebot.allergene(),
                angebot.allergenangabeVollstaendig(),
                angebot.merkmale(),
                hinweise(angebot)));
    }

    /** Step 7 of SF01: mark missing price or incomplete allergen information. */
    static List<String> hinweise(AngebotDaten angebot) {
        List<String> hinweise = new ArrayList<>();
        if (angebot.preis() == null) {
            hinweise.add(HINWEIS_PREIS_FEHLT);
        }
        if (!angebot.allergenangabeVollstaendig()) {
            hinweise.add(HINWEIS_ALLERGENE_UNVOLLSTAENDIG);
        }
        return List.copyOf(hinweise);
    }

    private static boolean preisPasst(BigDecimal preis, SuchfilterDto filter) {
        if (preis == null) {
            // Missing price stays visible with a hint as long as the other criteria match
            return true;
        }
        if (filter.preisMin() != null && preis.compareTo(filter.preisMin()) < 0) {
            return false;
        }
        return filter.preisMax() == null || preis.compareTo(filter.preisMax()) <= 0;
    }
}
