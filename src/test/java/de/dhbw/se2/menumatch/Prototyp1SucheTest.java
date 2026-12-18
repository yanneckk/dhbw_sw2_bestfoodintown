package de.dhbw.se2.menumatch;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import de.dhbw.se2.menumatch.ApiClient.Antwort;
import de.dhbw.se2.menumatch.nachweis.NachweisProtokoll;
import de.dhbw.se2.menumatch.nachweis.Testfall;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Prototyp 1 - SF01 Suche und Geo-Abfrage (S01 REST/JSON + PostGIS).
 * Runs the scenarios T01-T06 of chapter 11.5 against a real PostGIS database and the real HTTP interface.
 * Search position for T01-T05: 47.6550 / 9.4800 (Friedrichshafen, see demo data).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersKonfiguration.class)
@ExtendWith(NachweisProtokoll.class)
class Prototyp1SucheTest {

    private static final String STANDORT = "{\"breite\": 47.6550, \"laenge\": 9.4800}";

    @LocalServerPort
    int port;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    JdbcTemplate jdbc;

    ApiClient api;

    @BeforeEach
    void setUp() {
        api = new ApiClient(port, jsonMapper);
    }

    @Test
    @Testfall(id = "T01", ablauf = "SF01", eingabe = "Filter vegan, Preis bis 10 EUR, Blickrichtung 0 Grad",
            erwartet = "treffer_gefunden, nur passende Angebote")
    void t01_veganBisZehnEuro() {
        Antwort antwort = suche(0, "{\"ernaehrungsart\": \"vegan\", \"preis_max\": 10}");

        assertThat(antwort.httpStatus()).isEqualTo(200);
        assertThat(antwort.status()).isEqualTo("treffer_gefunden");
        List<String> gerichte = new ArrayList<>();
        for (JsonNode treffer : antwort.body().path("treffer")) {
            assertThat(treffer.path("entfernung_meter").asLong()).isLessThanOrEqualTo(500);
            for (JsonNode angebot : treffer.path("essensangebote")) {
                gerichte.add(angebot.path("bezeichnung").asString());
                assertThat(angebot.path("ernaehrungsart").asString()).isEqualTo("vegan");
                if (angebot.path("preis").isNull()) {
                    // Missing price stays visible but must carry a hint
                    assertThat(angebot.path("hinweise").toString()).contains("Preis nicht angegeben");
                } else {
                    assertThat(angebot.path("preis").decimalValue()).isLessThanOrEqualTo(new BigDecimal("10"));
                }
            }
        }
        // Erdnuss-Curry (11.50) and Schnitzel are excluded, closed and far away restaurants are not returned
        assertThat(gerichte).containsExactlyInAnyOrder("Buddha Bowl", "Gruener Salat", "Pommes Frites");

        protokolliere("T01", antwort, "treffer_gefunden, Angebote: " + gerichte);
    }

    @Test
    @Testfall(id = "T02", ablauf = "SF01", eingabe = "Vegan und Allergie Erdnuesse, Blickrichtung 180 Grad",
            erwartet = "keine_passenden_angebote")
    void t02_veganMitErdnussallergie() {
        Antwort antwort = suche(180, "{\"ernaehrungsart\": \"vegan\", \"allergien\": [\"erdnuesse\"]}");

        assertThat(antwort.status()).isEqualTo("keine_passenden_angebote");
        assertThat(antwort.body().path("treffer").size()).isZero();

        protokolliere("T02", antwort, antwort.status());
    }

    @Test
    @Testfall(id = "T03", ablauf = "SF01", eingabe = "Blickrichtung 270 Grad (Westen), dort kein Restaurant",
            erwartet = "keine_restaurants_im_blickfeld")
    void t03_keinRestaurantInBlickrichtung() {
        Antwort antwort = suche(270, "{}");

        assertThat(antwort.status()).isEqualTo("keine_restaurants_im_blickfeld");

        protokolliere("T03", antwort, antwort.status());
    }

    @Test
    @Testfall(id = "T04", ablauf = "SF01", eingabe = "Blickrichtung nicht aktiviert (null)",
            erwartet = "eingabedaten_unvollstaendig")
    void t04_blickrichtungFehlt() {
        Antwort antwort = api.post("/api/v1/suche",
                "{\"standort\": " + STANDORT + ", \"blickrichtung\": null, \"filter\": {}}");

        assertThat(antwort.status()).isEqualTo("eingabedaten_unvollstaendig");
        assertThat(antwort.body().path("hinweis").asString()).contains("Blickrichtung");

        protokolliere("T04", antwort, antwort.status() + " (" + antwort.body().path("hinweis").asString() + ")");
    }

    @Test
    @Testfall(id = "T05", ablauf = "SF01", eingabe = "Blickrichtung 180 Grad, Restaurant bei ca. 170 Grad",
            erwartet = "im Blickfeld")
    void t05_restaurantBei170GradImBlickfeld() {
        Antwort antwort = suche(180, "{}");

        assertThat(antwort.status()).isEqualTo("treffer_gefunden");
        JsonNode thai = null;
        for (JsonNode treffer : antwort.body().path("treffer")) {
            if (treffer.path("restaurant").path("name").asString().equals("Thai am See")) {
                thai = treffer;
            }
        }
        assertThat(thai).as("Restaurant 'Thai am See' bei ca. 170 Grad").isNotNull();
        assertThat(thai.path("richtung_grad").asInt()).isBetween(165, 175);

        protokolliere("T05", antwort, "'Thai am See' im Blickfeld, Richtung "
                + thai.path("richtung_grad").asInt() + " Grad, Entfernung "
                + thai.path("entfernung_meter").asLong() + " m");
    }

    @Test
    @Testfall(id = "T06", ablauf = "SF01", eingabe = "100 Restaurants, 2000 Anfragen (20 parallel)",
            erwartet = "95 % unter 500 ms")
    void t06_lasttest() throws Exception {
        // Separate area (Ravensburg) so that the demo data is not affected
        double zentrumBreite = 47.7815;
        double zentrumLaenge = 9.6116;
        legeLasttestRestaurantsAn(100, zentrumBreite, zentrumLaenge);

        String body = "{\"standort\": {\"breite\": %s, \"laenge\": %s}, \"blickrichtung\": %d, "
                + "\"filter\": {\"ernaehrungsart\": \"vegetarisch\", \"preis_max\": 15, \"allergien\": [\"sellerie\"]}}";

        // Warm-up (JIT, connection pool), not counted
        for (int i = 0; i < 50; i++) {
            api.post("/api/v1/suche", body.formatted(zentrumBreite, zentrumLaenge, i * 7 % 360));
        }

        int anfragen = 2000;
        List<Long> dauernMs = Collections.synchronizedList(new ArrayList<>());
        List<String> status = Collections.synchronizedList(new ArrayList<>());
        long gesamtStart = System.nanoTime();
        try (ExecutorService pool = Executors.newFixedThreadPool(20)) {
            List<Future<?>> laeufe = new ArrayList<>();
            for (int i = 0; i < anfragen; i++) {
                int blickrichtung = ThreadLocalRandom.current().nextInt(360);
                laeufe.add(pool.submit(() -> {
                    Antwort a = api.post("/api/v1/suche", body.formatted(zentrumBreite, zentrumLaenge, blickrichtung));
                    dauernMs.add(a.dauerNanos() / 1_000_000);
                    status.add(a.status());
                }));
            }
            for (Future<?> lauf : laeufe) {
                lauf.get();
            }
        }
        long gesamtMs = (System.nanoTime() - gesamtStart) / 1_000_000;

        List<Long> sortiert = new ArrayList<>(dauernMs);
        Collections.sort(sortiert);
        long p50 = sortiert.get((int) Math.ceil(0.50 * sortiert.size()) - 1);
        long p95 = sortiert.get((int) Math.ceil(0.95 * sortiert.size()) - 1);
        long p99 = sortiert.get((int) Math.ceil(0.99 * sortiert.size()) - 1);
        long max = sortiert.getLast();
        long unter500 = sortiert.stream().filter(d -> d < 500).count();
        double anteil = 100.0 * unter500 / sortiert.size();
        long mitTreffern = status.stream().filter("treffer_gefunden"::equals).count();

        assertThat(sortiert).hasSize(anfragen);
        assertThat(mitTreffern).as("Anfragen mit Treffern").isPositive();
        assertThat(anteil).as("Anteil der Anfragen unter 500 ms").isGreaterThanOrEqualTo(95.0);

        String messwerte = String.format(
                "Anfragen: %d (20 parallel), Gesamtdauer: %d ms, Durchsatz: %.0f Anfragen/s%n"
                        + "Antwortzeiten: p50 = %d ms, p95 = %d ms, p99 = %d ms, max = %d ms%n"
                        + "Anteil unter 500 ms: %.2f %% (%d von %d)%n"
                        + "Anfragen mit Status treffer_gefunden: %d",
                anfragen, gesamtMs, anfragen * 1000.0 / gesamtMs, p50, p95, p99, max, anteil, unter500, anfragen,
                mitTreffern);
        NachweisProtokoll.tatsaechlich("T06", String.format("p95 = %d ms, %.2f %% unter 500 ms", p95, anteil));
        NachweisProtokoll.detail("T06", messwerte);
        System.out.println(messwerte);
    }

    private Antwort suche(int blickrichtung, String filter) {
        return api.post("/api/v1/suche",
                "{\"standort\": " + STANDORT + ", \"blickrichtung\": " + blickrichtung + ", \"filter\": " + filter + "}");
    }

    private void protokolliere(String id, Antwort antwort, String ergebnis) {
        NachweisProtokoll.tatsaechlich(id, ergebnis);
        NachweisProtokoll.detail(id, "HTTP " + antwort.httpStatus() + "\n" + api.formatiert(antwort.body()));
    }

    /** Creates restaurants at random positions within 450 m around the centre, each with three dishes. */
    private void legeLasttestRestaurantsAn(int anzahl, double zentrumBreite, double zentrumLaenge) {
        Integer vorhanden = jdbc.queryForObject(
                "SELECT count(*) FROM restaurant WHERE name LIKE 'Lasttest Restaurant %'", Integer.class);
        if (vorhanden != null && vorhanden >= anzahl) {
            return;
        }
        ThreadLocalRandom zufall = ThreadLocalRandom.current();
        String[] arten = {"VEGAN", "VEGETARISCH", "NICHT_VEGETARISCH"};
        String[] allergene = {"GLUTEN", "MILCH", "SELLERIE", "EIER", "SOJA"};
        for (int i = 1; i <= anzahl; i++) {
            double entfernung = zufall.nextDouble(20, 450);
            double richtung = Math.toRadians(zufall.nextDouble(360));
            double breite = zentrumBreite + entfernung * Math.cos(richtung) / 111_320.0;
            double laenge = zentrumLaenge
                    + entfernung * Math.sin(richtung) / (111_320.0 * Math.cos(Math.toRadians(zentrumBreite)));
            Long restaurantId = jdbc.queryForObject("""
                    INSERT INTO restaurant (gastronom_id, name, adresse, breite, laenge, oeffnungszeiten)
                    VALUES (2, ?, ?, ?, ?, 'Mo-So 11:00-22:00') RETURNING id
                    """, Long.class, "Lasttest Restaurant " + i, "Lastteststrasse " + i + ", 88212 Ravensburg",
                    breite, laenge);
            Long karteId = jdbc.queryForObject(
                    "INSERT INTO speisekarte (restaurant_id, bezeichnung, version) VALUES (?, 'Standardkarte', 1) RETURNING id",
                    Long.class, restaurantId);
            for (int g = 1; g <= 3; g++) {
                Long angebotId = jdbc.queryForObject("""
                        INSERT INTO essensangebot (speisekarte_id, bezeichnung, preis, ernaehrungsart, allergenangabe_vollstaendig)
                        VALUES (?, ?, ?, ?, TRUE) RETURNING id
                        """, Long.class, karteId, "Gericht " + g, new BigDecimal(zufall.nextInt(5, 25)),
                        arten[zufall.nextInt(arten.length)]);
                jdbc.update("INSERT INTO essensangebot_allergen (essensangebot_id, allergen) VALUES (?, ?)",
                        angebotId, allergene[zufall.nextInt(allergene.length)]);
                jdbc.update("INSERT INTO essensangebot_merkmal (essensangebot_id, merkmal_code) VALUES (?, 'REGIONAL')",
                        angebotId);
            }
        }
    }
}
