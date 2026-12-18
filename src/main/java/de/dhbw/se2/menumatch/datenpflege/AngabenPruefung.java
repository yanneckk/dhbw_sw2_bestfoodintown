package de.dhbw.se2.menumatch.datenpflege;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;
import de.dhbw.se2.menumatch.domain.MerkmalKatalog;

/**
 * SF05 (secondary) - Restaurant- und Speisekartenangaben pruefen.
 * Included by SF03 and SF04 so that the validation logic exists only once (figure 7).
 */
@Component
public class AngabenPruefung {

    /** At least one time range such as "11:00-22:00"; every time must be a valid clock time. */
    private static final Pattern ZEITRAUM = Pattern.compile("(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})");

    private final RestaurantRepository restaurantRepository;
    private final MerkmalKatalog merkmalKatalog;

    public AngabenPruefung(RestaurantRepository restaurantRepository, MerkmalKatalog merkmalKatalog) {
        this.restaurantRepository = restaurantRepository;
        this.merkmalKatalog = merkmalKatalog;
    }

    /**
     * @param formular            input of the Gastronom
     * @param eigeneRestaurantId  id of the restaurant being edited (SF04) or null for a new one (SF03)
     */
    public Pruefergebnis pruefe(RestaurantFormular formular, Long eigeneRestaurantId) {
        List<String> korrektur = new ArrayList<>();
        List<String> hinweise = new ArrayList<>();

        // Mandatory data of the restaurant
        pruefeText(formular.getName(), "Name", 100, korrektur);
        pruefeText(formular.getAdresse(), "Adresse", 200, korrektur);
        if (formular.getBreite() == null || formular.getLaenge() == null) {
            korrektur.add("Standort (Breite und Laenge) ist ein Pflichtfeld");
        } else if (formular.getBreite() < -90 || formular.getBreite() > 90
                || formular.getLaenge() < -180 || formular.getLaenge() > 180) {
            korrektur.add("Standort ungueltig: Breite -90 bis 90, Laenge -180 bis 180");
        }
        if (istLeer(formular.getOeffnungszeiten())) {
            korrektur.add("Oeffnungszeiten sind ein Pflichtfeld");
        } else if (!gueltigeOeffnungszeiten(formular.getOeffnungszeiten())) {
            korrektur.add("Oeffnungszeiten enthalten keine gueltigen Uhrzeiten (z.B. Mo-Fr 11:00-22:00)");
        }
        pruefeText(formular.getSpeisekarteBezeichnung(), "Bezeichnung der Speisekarte", 100, korrektur);

        // At least one dish with name and diet type; price > 0 if set
        List<AngebotFormular> angebote = formular.ausgefuellteAngebote();
        if (angebote.isEmpty()) {
            korrektur.add("Mindestens ein Essensangebot mit Bezeichnung und Ernaehrungsart ist erforderlich");
        }
        for (int i = 0; i < angebote.size(); i++) {
            AngebotFormular angebot = angebote.get(i);
            String zeile = "Essensangebot " + (i + 1) + ": ";
            pruefeText(angebot.getBezeichnung(), zeile + "Bezeichnung", 100, korrektur);
            if (angebot.getBeschreibung() != null && angebot.getBeschreibung().length() > 500) {
                korrektur.add(zeile + "Beschreibung darf hoechstens 500 Zeichen lang sein");
            }
            if (!gueltigeErnaehrungsart(angebot.getErnaehrungsart())) {
                korrektur.add(zeile + "Ernaehrungsart ist ein Pflichtfeld (vegan, vegetarisch, nicht vegetarisch)");
            }
            if (angebot.getPreis() != null && angebot.getPreis().compareTo(BigDecimal.ZERO) <= 0) {
                korrektur.add(zeile + "Preis muss groesser als 0,00 EUR sein");
            }
            if (!angebot.getAllergene().stream().allMatch(AngabenPruefung::gueltigesAllergen)) {
                korrektur.add(zeile + "Unbekanntes Allergen (nur die 14 Hauptallergene nach LMIV)");
            }
            if (!merkmalKatalog.enthaeltAlle(new HashSet<>(angebot.getMerkmale()))) {
                korrektur.add(zeile + "Unbekanntes Merkmal (nur Werte aus dem Merkmalskatalog)");
            }
            // Non-blocking hints: dish is saved anyway and marked (F03)
            String name = angebot.getBezeichnung() == null ? "?" : angebot.getBezeichnung().trim();
            if (angebot.getPreis() == null) {
                hinweise.add("'" + name + "': " + Essensangebot.HINWEIS_PREIS_FEHLT);
            }
            if (!angebot.isAllergenangabeVollstaendig()) {
                hinweise.add("'" + name + "': " + Essensangebot.HINWEIS_ALLERGENE_UNVOLLSTAENDIG);
            }
        }

        // Name and address must stay unique
        boolean duplikat = !istLeer(formular.getName()) && !istLeer(formular.getAdresse())
                && restaurantRepository.existiertMitNameUndAdresse(formular.getName(), formular.getAdresse(),
                eigeneRestaurantId);

        return new Pruefergebnis(List.copyOf(korrektur), duplikat, List.copyOf(hinweise));
    }

    private static void pruefeText(String wert, String feld, int maxLaenge, List<String> korrektur) {
        if (istLeer(wert)) {
            korrektur.add(feld + " ist ein Pflichtfeld");
        } else if (wert.trim().length() > maxLaenge) {
            korrektur.add(feld + " darf hoechstens " + maxLaenge + " Zeichen lang sein");
        }
    }

    static boolean gueltigeOeffnungszeiten(String text) {
        Matcher matcher = ZEITRAUM.matcher(text);
        boolean gefunden = false;
        while (matcher.find()) {
            gefunden = true;
            for (int gruppe = 1; gruppe <= 4; gruppe += 2) {
                int stunde = Integer.parseInt(matcher.group(gruppe));
                int minute = Integer.parseInt(matcher.group(gruppe + 1));
                // 24:00 is allowed as closing time
                boolean gueltig = (stunde < 24 && minute < 60) || (stunde == 24 && minute == 0);
                if (!gueltig) {
                    return false;
                }
            }
        }
        return gefunden;
    }

    private static boolean gueltigeErnaehrungsart(String wert) {
        if (istLeer(wert)) {
            return false;
        }
        try {
            Ernaehrungsart.vonCode(wert);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean gueltigesAllergen(String wert) {
        try {
            Allergen.vonCode(wert);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean istLeer(String text) {
        return text == null || text.isBlank();
    }
}
