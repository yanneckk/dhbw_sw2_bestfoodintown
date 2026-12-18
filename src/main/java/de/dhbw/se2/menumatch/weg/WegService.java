package de.dhbw.se2.menumatch.weg;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Wegestatus;
import de.dhbw.se2.menumatch.weg.Wegeergebnis.Weg;

/**
 * SF02 - Lauf- oder Fahrweg ermitteln (Prototyp 2).
 * Follows the activity diagram (figure 4): validate input, look up the restaurant location in own data,
 * let the map service calculate the route and return it. The map service is only called for an
 * explicit route request, never for the normal search (NF03).
 */
@Service
public class WegService {

    private final JdbcTemplate jdbc;
    private final KartendienstSchnittstelle kartendienst;

    public WegService(JdbcTemplate jdbc, KartendienstSchnittstelle kartendienst) {
        this.jdbc = jdbc;
        this.kartendienst = kartendienst;
    }

    public Wegeergebnis ermittleWeg(WeganfrageDto anfrage) {
        // Steps 1-2: start, restaurant and route type complete?
        if (anfrage == null || anfrage.start() == null || !anfrage.start().istGueltig()
                || anfrage.restaurantKennung() == null || anfrage.wegart() == null) {
            return Wegeergebnis.ohneWeg(Wegestatus.EINGABEDATEN_UNVOLLSTAENDIG,
                    "Startstandort, Restaurant oder Wegart fehlt bzw. ist ungueltig");
        }

        // Steps 3-4: target location from own data, restaurant must be active
        Optional<Standort> ziel = standortAktivesRestaurant(anfrage.restaurantKennung());
        if (ziel.isEmpty()) {
            return Wegeergebnis.ohneWeg(Wegestatus.RESTAURANT_NICHT_VERFUEGBAR,
                    "Restaurant nicht verfuegbar oder ohne Standort");
        }

        // Steps 5-6: route between start and target via the map service (S03)
        Routendaten route = kartendienst.berechneWeg(anfrage.start(), ziel.get(), anfrage.wegart());
        if (!route.gefunden()) {
            return Wegeergebnis.ohneWeg(Wegestatus.KEIN_WEG_GEFUNDEN, route.hinweis());
        }

        // Step 7: assign route to the restaurant; the course ends at the restaurant location
        List<Standort> verlauf = new ArrayList<>(route.verlauf());
        double distanz = route.distanzMeter();
        if (verlauf.isEmpty() || !verlauf.getLast().equals(ziel.get())) {
            if (!verlauf.isEmpty()) {
                distanz += verlauf.getLast().distanzBerechnen(ziel.get());
            }
            verlauf.add(ziel.get());
        }
        Weg weg = new Weg(anfrage.wegart(), List.copyOf(verlauf), Math.round(distanz),
                Math.max(1, Math.round(Math.ceil(route.dauerMinuten()))));
        return new Wegeergebnis(Wegestatus.WEG_GEFUNDEN, weg, null);
    }

    private Optional<Standort> standortAktivesRestaurant(UUID kennung) {
        return jdbc.query("SELECT breite, laenge FROM restaurant WHERE kennung = ? AND status = 'AKTIV'",
                        (rs, i) -> new Standort(rs.getDouble("breite"), rs.getDouble("laenge")), kennung)
                .stream()
                .findFirst();
    }
}
