package de.dhbw.se2.menumatch;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.BindMode;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import de.dhbw.se2.menumatch.ApiClient.Antwort;
import de.dhbw.se2.menumatch.nachweis.NachweisProtokoll;
import de.dhbw.se2.menumatch.nachweis.Testfall;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Prototyp 2 - SF02 Wegermittlung (S01 REST/JSON + S03 self-hosted GraphHopper).
 * Builds the GraphHopper image from {@code graphhopper/Dockerfile}, imports the OSM test network of
 * Friedrichshafen and runs the scenarios T07-T09 of chapter 11.5.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersKonfiguration.class)
@Testcontainers
@ExtendWith(NachweisProtokoll.class)
class Prototyp2WegTest {

    private static final String START = "{\"breite\": 47.6550, \"laenge\": 9.4800}";
    /** Start point on the lake (Bodensee), far away from any road. */
    private static final String START_OHNE_WEGENETZ = "{\"breite\": 47.6400, \"laenge\": 9.4800}";
    private static final String SEEGARTEN = "11111111-1111-1111-1111-111111111111";
    private static final String ZEPPELIN_GRILL = "22222222-2222-2222-2222-222222222222";
    private static final String GESCHLOSSENES_BISTRO = "55555555-5555-5555-5555-555555555555";

    @Container
    static final GenericContainer<?> GRAPHHOPPER = new GenericContainer<>(
            new ImageFromDockerfile("menumatch-graphhopper-test", false)
                    .withFileFromPath(".", Path.of("graphhopper")))
            .withFileSystemBind(Path.of("data/osm").toAbsolutePath().toString(), "/data/osm", BindMode.READ_ONLY)
            .withEnv("OSM_DATEI", "/data/osm/testnetz-friedrichshafen.osm")
            .withExposedPorts(8989)
            .waitingFor(Wait.forHttp("/health").forPort(8989).withStartupTimeout(Duration.ofMinutes(3)));

    @DynamicPropertySource
    static void kartendienst(DynamicPropertyRegistry registry) {
        registry.add("menumatch.kartendienst.basis-url",
                () -> "http://" + GRAPHHOPPER.getHost() + ":" + GRAPHHOPPER.getMappedPort(8989));
    }

    @LocalServerPort
    int port;

    @Autowired
    JsonMapper jsonMapper;

    ApiClient api;

    @BeforeEach
    void setUp() {
        api = new ApiClient(port, jsonMapper);
    }

    @Test
    @Testfall(id = "T07", ablauf = "SF02", eingabe = "Laufweg und Fahrweg zu aktivem Restaurant (Zeppelin Grill)",
            erwartet = "weg_gefunden, Verlauf endet am Restaurant")
    void t07_wegZuAktivemRestaurant() {
        Antwort laufweg = weg(START, ZEPPELIN_GRILL, "laufweg");
        Antwort fahrweg = weg(START, ZEPPELIN_GRILL, "fahrweg");

        for (Antwort antwort : new Antwort[] {laufweg, fahrweg}) {
            assertThat(antwort.httpStatus()).isEqualTo(200);
            assertThat(antwort.status()).isEqualTo("weg_gefunden");
            JsonNode weg = antwort.body().path("weg");
            assertThat(weg.path("distanz_meter").asLong()).isPositive();
            assertThat(weg.path("dauer_minuten").asLong()).isPositive();
            JsonNode verlauf = weg.path("verlauf");
            assertThat(verlauf.size()).isGreaterThanOrEqualTo(2);
            JsonNode letzterPunkt = verlauf.get(verlauf.size() - 1);
            assertThat(letzterPunkt.path("breite").asDouble()).isEqualTo(47.65733);
            assertThat(letzterPunkt.path("laenge").asDouble()).isEqualTo(9.482);
        }
        // Both route types are served by one GraphHopper instance with different profiles
        long dauerLaufweg = laufweg.body().path("weg").path("dauer_minuten").asLong();
        long dauerFahrweg = fahrweg.body().path("weg").path("dauer_minuten").asLong();
        assertThat(dauerLaufweg).isGreaterThan(dauerFahrweg);

        NachweisProtokoll.tatsaechlich("T07", String.format(
                "weg_gefunden; Laufweg %d m / %d min, Fahrweg %d m / %d min; Verlauf endet am Restaurant",
                laufweg.body().path("weg").path("distanz_meter").asLong(), dauerLaufweg,
                fahrweg.body().path("weg").path("distanz_meter").asLong(), dauerFahrweg));
        NachweisProtokoll.detail("T07", "Laufweg: HTTP " + laufweg.httpStatus() + "\n" + api.formatiert(laufweg.body()));
        NachweisProtokoll.detail("T07", "Fahrweg: HTTP " + fahrweg.httpStatus() + "\n" + api.formatiert(fahrweg.body()));
    }

    @Test
    @Testfall(id = "T08", ablauf = "SF02", eingabe = "Start abseits des Wegenetzes (47.6400 / 9.4800, Bodensee)",
            erwartet = "kein_weg_gefunden")
    void t08_startAbseitsDesWegenetzes() {
        Antwort antwort = weg(START_OHNE_WEGENETZ, SEEGARTEN, "laufweg");

        assertThat(antwort.status()).isEqualTo("kein_weg_gefunden");
        assertThat(antwort.body().path("weg").isNull()).isTrue();

        protokolliere("T08", antwort);
    }

    @Test
    @Testfall(id = "T09", ablauf = "SF02", eingabe = "Weg zu geschlossenem Restaurant (Geschlossenes Bistro)",
            erwartet = "restaurant_nicht_verfuegbar")
    void t09_restaurantGeschlossen() {
        Antwort antwort = weg(START, GESCHLOSSENES_BISTRO, "laufweg");

        assertThat(antwort.status()).isEqualTo("restaurant_nicht_verfuegbar");

        protokolliere("T09", antwort);
    }

    @Test
    @Testfall(id = "Z01", ablauf = "SF02", eingabe = "Wegart fehlt",
            erwartet = "eingabedaten_unvollstaendig")
    void z01_wegartFehlt() {
        Antwort antwort = api.post("/api/v1/weg",
                "{\"start\": " + START + ", \"restaurant_kennung\": \"" + SEEGARTEN + "\"}");

        assertThat(antwort.status()).isEqualTo("eingabedaten_unvollstaendig");

        protokolliere("Z01", antwort);
    }

    @Test
    @Testfall(id = "Z02", ablauf = "SF02", eingabe = "Unbekannte Restaurant-Kennung",
            erwartet = "restaurant_nicht_verfuegbar")
    void z02_unbekanntesRestaurant() {
        Antwort antwort = weg(START, "99999999-9999-9999-9999-999999999999", "fahrweg");

        assertThat(antwort.status()).isEqualTo("restaurant_nicht_verfuegbar");

        protokolliere("Z02", antwort);
    }

    private Antwort weg(String start, String kennung, String wegart) {
        return api.post("/api/v1/weg", "{\"start\": " + start + ", \"restaurant_kennung\": \"" + kennung
                + "\", \"wegart\": \"" + wegart + "\"}");
    }

    private void protokolliere(String id, Antwort antwort) {
        NachweisProtokoll.tatsaechlich(id, antwort.status() + " (" + antwort.body().path("hinweis").asString() + ")");
        NachweisProtokoll.detail(id, "HTTP " + antwort.httpStatus() + "\n" + api.formatiert(antwort.body()));
    }
}
