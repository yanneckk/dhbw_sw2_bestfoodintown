package de.dhbw.se2.menumatch.suche;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.dhbw.se2.menumatch.domain.MerkmalKatalog;
import de.dhbw.se2.menumatch.domain.Suchstatus;
import de.dhbw.se2.menumatch.suche.GeoAbfrage.AngebotDaten;
import de.dhbw.se2.menumatch.suche.GeoAbfrage.RestaurantImBlickfeld;
import de.dhbw.se2.menumatch.suche.Suchergebnis.PassendesAngebot;
import de.dhbw.se2.menumatch.suche.Suchergebnis.RestaurantInfo;
import de.dhbw.se2.menumatch.suche.Suchergebnis.Treffer;

/**
 * SF01 - Passende Essensangebote ermitteln (Prototyp 1).
 * Follows the activity diagram (figure 3): validate input, find restaurants in the field of view,
 * filter dishes, add hints and return the result. Nothing is stored (no user profiles, no search history).
 */
@Service
public class SucheService {

    private final GeoAbfrage geoAbfrage;
    private final MerkmalKatalog merkmalKatalog;
    private final double reichweiteMeter;
    private final double halbesBlickfeldGrad;

    public SucheService(GeoAbfrage geoAbfrage, MerkmalKatalog merkmalKatalog,
                        @Value("${menumatch.suche.reichweite-meter:500}") double reichweiteMeter,
                        @Value("${menumatch.suche.halbes-blickfeld-grad:45}") double halbesBlickfeldGrad) {
        this.geoAbfrage = geoAbfrage;
        this.merkmalKatalog = merkmalKatalog;
        this.reichweiteMeter = reichweiteMeter;
        this.halbesBlickfeldGrad = halbesBlickfeldGrad;
    }

    @Transactional(readOnly = true)
    public Suchergebnis sucheEssensangebote(SuchanfrageDto anfrage) {
        // Steps 1-2: input complete and valid?
        Optional<String> eingabefehler = pruefeEingabe(anfrage);
        if (eingabefehler.isPresent()) {
            return Suchergebnis.ohneTreffer(Suchstatus.EINGABEDATEN_UNVOLLSTAENDIG, eingabefehler.get());
        }

        // Step 3: active restaurants in range and in the field of view (PostGIS)
        List<RestaurantImBlickfeld> restaurants = geoAbfrage.restaurantsImBlickfeld(
                anfrage.standort(), anfrage.blickrichtung(), reichweiteMeter, halbesBlickfeldGrad);
        if (restaurants.isEmpty()) {
            return Suchergebnis.ohneTreffer(Suchstatus.KEINE_RESTAURANTS_IM_BLICKFELD,
                    "Keine Restaurants im Blickfeld");
        }

        // Steps 5-8: filter dishes and compile the result list
        Map<Long, List<AngebotDaten>> angebote = geoAbfrage.angeboteDerAktuellenSpeisekarte(
                restaurants.stream().map(RestaurantImBlickfeld::id).toList());
        List<Treffer> treffer = new ArrayList<>();
        for (RestaurantImBlickfeld restaurant : restaurants) {
            List<PassendesAngebot> passende = angebote.getOrDefault(restaurant.id(), List.of()).stream()
                    .map(angebot -> FilterPruefung.pruefen(angebot, anfrage.filter()))
                    .flatMap(Optional::stream)
                    .toList();
            if (!passende.isEmpty()) {
                treffer.add(new Treffer(
                        new RestaurantInfo(restaurant.kennung(), restaurant.name(), restaurant.adresse(),
                                restaurant.standort(), restaurant.oeffnungszeiten()),
                        Math.round(restaurant.entfernungMeter()),
                        (int) Math.round(restaurant.richtungGrad()) % 360,
                        passende));
            }
        }
        if (treffer.isEmpty()) {
            return Suchergebnis.ohneTreffer(Suchstatus.KEINE_PASSENDEN_ANGEBOTE,
                    "Keine passenden Angebote zu den Filtern");
        }
        // Step 9: return result list to the Basis-App
        return new Suchergebnis(Suchstatus.TREFFER_GEFUNDEN, List.copyOf(treffer), null);
    }

    /** Checks completeness and validity of location, heading and filter (assertions of chapter 7.2). */
    private Optional<String> pruefeEingabe(SuchanfrageDto anfrage) {
        List<String> fehler = new ArrayList<>();
        if (anfrage == null) {
            return Optional.of("Suchanfrage fehlt");
        }
        if (anfrage.standort() == null || !anfrage.standort().istGueltig()) {
            fehler.add("Standort fehlt oder ist ungueltig (Breite -90..90, Laenge -180..180)");
        }
        if (anfrage.blickrichtung() == null) {
            fehler.add("Blickrichtung fehlt (Kompass nicht aktiviert)");
        } else if (anfrage.blickrichtung() < 0 || anfrage.blickrichtung() >= 360) {
            fehler.add("Blickrichtung muss zwischen 0 und unter 360 Grad liegen");
        }
        SuchfilterDto filter = anfrage.filter();
        if (filter == null) {
            fehler.add("Suchfilter fehlt");
        } else {
            if (istNegativ(filter.preisMin()) || istNegativ(filter.preisMax())) {
                fehler.add("Preisgrenzen duerfen nicht negativ sein");
            }
            if (filter.preisMin() != null && filter.preisMax() != null
                    && filter.preisMin().compareTo(filter.preisMax()) > 0) {
                fehler.add("preis_min muss kleiner oder gleich preis_max sein");
            }
            if (!Collections.disjoint(filter.vorlieben(), filter.abneigungen())) {
                fehler.add("Ein Merkmal darf nicht gleichzeitig Vorliebe und Abneigung sein");
            }
            if (!merkmalKatalog.enthaeltAlle(filter.vorlieben()) || !merkmalKatalog.enthaeltAlle(filter.abneigungen())) {
                fehler.add("Unbekanntes Merkmal (nur Werte aus dem Merkmalskatalog erlaubt)");
            }
        }
        return fehler.isEmpty() ? Optional.empty() : Optional.of(String.join("; ", fehler));
    }

    private static boolean istNegativ(BigDecimal wert) {
        return wert != null && wert.signum() < 0;
    }
}
