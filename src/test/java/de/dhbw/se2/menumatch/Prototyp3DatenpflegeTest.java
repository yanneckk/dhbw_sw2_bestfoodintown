package de.dhbw.se2.menumatch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.FlashMap;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Suchstatus;
import de.dhbw.se2.menumatch.nachweis.NachweisProtokoll;
import de.dhbw.se2.menumatch.nachweis.Testfall;
import de.dhbw.se2.menumatch.suche.SuchanfrageDto;
import de.dhbw.se2.menumatch.suche.SucheService;
import de.dhbw.se2.menumatch.suche.Suchergebnis;
import de.dhbw.se2.menumatch.suche.SuchfilterDto;

/**
 * Prototyp 3 - SF03/SF04 (+SF05) Datenpflege (S02 web UI with Spring Security, transactions on PostgreSQL).
 * The tests submit the HTML forms of the Gastronom dialogs like a browser (incl. CSRF token) and check the
 * database state afterwards. Runs the scenarios T10-T16 of chapter 11.5.
 * Each test works on its own restaurant so that the demo data stays unchanged.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersKonfiguration.class)
@ExtendWith(NachweisProtokoll.class)
class Prototyp3DatenpflegeTest {

    private static final String WIRT = "wirt@seegarten.example";
    private static final String KOCH = "koch@hafenkiste.example";
    private static final AtomicInteger ZAEHLER = new AtomicInteger();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    SucheService sucheService;

    @Autowired
    TransactionTemplate transaktion;

    /** Flash attributes (success message and hints) of the last form submission. */
    private FlashMap letzteFlashMap = new FlashMap();

    @Test
    @Testfall(id = "T10", ablauf = "SF03", eingabe = "Vollstaendige Angaben (Restaurant 130 m nordoestlich der Suchposition)",
            erwartet = "angelegt, in SF01 auffindbar")
    void t10_vollstaendigeAngabenAngelegtUndAuffindbar() throws Exception {
        String name = "T10 Neues Lokal " + ZAEHLER.incrementAndGet();
        MockHttpServletResponse antwort = anlegen(name, "Romanshorner Platz 1, 88045 Friedrichshafen",
                "Mo-So 11:00-22:00", Map.of(
                        "angebote[0].bezeichnung", "Linsen-Dal",
                        "angebote[0].ernaehrungsart", "VEGAN",
                        "angebote[0].preis", "10.50",
                        "angebote[0].allergenangabeVollstaendig", "true"));

        assertThat(antwort.getRedirectedUrl()).isEqualTo("/datenpflege");
        assertThat(anzahlRestaurants(name)).isEqualTo(1);

        // SF01 directly afterwards: position 47.6550 / 9.4800, heading 30 degrees
        Suchergebnis suche = sucheService.sucheEssensangebote(new SuchanfrageDto(
                new Standort(47.6550, 9.4800), 30.0, new SuchfilterDto(null, null, null, null, null, null)));
        assertThat(suche.status()).isEqualTo(Suchstatus.TREFFER_GEFUNDEN);
        assertThat(suche.treffer()).anySatisfy(t -> assertThat(t.restaurant().name()).isEqualTo(name));

        NachweisProtokoll.tatsaechlich("T10", "Weiterleitung zur Uebersicht, 1 Datensatz angelegt, in SF01 mit Status "
                + suche.status().code() + " gefunden");
        NachweisProtokoll.detail("T10", "Meldung: " + letzteFlashMap.get("meldung"));
    }

    @Test
    @Testfall(id = "T11", ablauf = "SF03", eingabe = "Gleicher Name und gleiche Adresse wie 'Seegarten Veggie'",
            erwartet = "Hinweis, kein zweiter Eintrag")
    void t11_duplikat() throws Exception {
        MockHttpServletResponse antwort = anlegen("Seegarten Veggie", "Karlstrasse 10, 88045 Friedrichshafen",
                "Mo-So 11:00-22:00", Map.of(
                        "angebote[0].bezeichnung", "Testgericht",
                        "angebote[0].ernaehrungsart", "VEGAN"));

        String html = antwort.getContentAsString();
        assertThat(antwort.getStatus()).isEqualTo(200);
        assertThat(html).contains("existiert bereits");
        assertThat(anzahlRestaurants("Seegarten Veggie")).isEqualTo(1);

        NachweisProtokoll.tatsaechlich("T11", "Formular erneut angezeigt mit Hinweis 'existiert bereits', "
                + "weiterhin genau 1 Eintrag 'Seegarten Veggie'");
        NachweisProtokoll.detail("T11", korrekturhinweise(html));
    }

    @Test
    @Testfall(id = "T12", ablauf = "SF03", eingabe = "Oeffnungszeiten fehlen",
            erwartet = "Korrekturhinweis, nichts gespeichert")
    void t12_oeffnungszeitenFehlen() throws Exception {
        String name = "T12 Ohne Oeffnungszeiten " + ZAEHLER.incrementAndGet();
        MockHttpServletResponse antwort = anlegen(name, "Testweg 12, 88045 Friedrichshafen", "", Map.of(
                "angebote[0].bezeichnung", "Testgericht",
                "angebote[0].ernaehrungsart", "VEGETARISCH",
                "angebote[0].preis", "8.00"));

        assertThat(antwort.getContentAsString()).contains("Oeffnungszeiten sind ein Pflichtfeld");
        assertThat(anzahlRestaurants(name)).isZero();

        NachweisProtokoll.tatsaechlich("T12", "Korrekturhinweis 'Oeffnungszeiten sind ein Pflichtfeld', 0 Datensaetze gespeichert");
        NachweisProtokoll.detail("T12", korrekturhinweise(antwort.getContentAsString()));
    }

    @Test
    @Testfall(id = "T13", ablauf = "SF04", eingabe = "Preis geaendert (10.50 -> 11.90), neues Angebot ohne Preis",
            erwartet = "neue Version aktiv, Hinweis gesetzt")
    void t13_preisGeaendertNeuesAngebotOhnePreis() throws Exception {
        long id = legeTestrestaurantAn("T13");
        long versionVorher = restaurantVersion(id);

        MockHttpServletResponse antwort = aktualisieren(id, versionVorher, "Mo-So 11:00-22:00", Map.of(
                "angebote[0].bezeichnung", "Linsen-Dal",
                "angebote[0].ernaehrungsart", "VEGAN",
                "angebote[0].preis", "11.90",
                "angebote[0].allergenangabeVollstaendig", "true",
                "angebote[1].bezeichnung", "Tagessuppe",
                "angebote[1].ernaehrungsart", "VEGETARISCH",
                "angebote[1].allergenangabeVollstaendig", "true"));

        assertThat(antwort.getRedirectedUrl()).isEqualTo("/datenpflege");
        Map<String, Object> karte = aktuelleSpeisekarte(id);
        assertThat(karte.get("version")).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM speisekarte WHERE restaurant_id = ?", Integer.class, id))
                .isEqualTo(2);
        assertThat(preis(id, "Linsen-Dal")).isEqualByComparingTo("11.90");
        assertThat(preis(id, "Tagessuppe")).isNull();
        @SuppressWarnings("unchecked")
        List<String> hinweise = (List<String>) letzteFlashMap.get("hinweise");
        assertThat(hinweise).containsExactly("'Tagessuppe': Preis nicht angegeben");

        // The hint is also delivered to the Basis-App in SF01
        Suchergebnis suche = sucheService.sucheEssensangebote(new SuchanfrageDto(
                new Standort(47.6550, 9.4800), 30.0, new SuchfilterDto(null, null, null, null, null, null)));
        assertThat(suche.treffer().stream().flatMap(t -> t.essensangebote().stream())
                .filter(a -> a.bezeichnung().equals("Tagessuppe")))
                .allSatisfy(a -> assertThat(a.hinweise()).contains("Preis nicht angegeben"));

        NachweisProtokoll.tatsaechlich("T13", "Speisekarte Version 2 aktiv (Version 1 archiviert), Preis Linsen-Dal 11.90, "
                + "Hinweis: " + hinweise);
    }

    @Test
    @Testfall(id = "T14", ablauf = "SF04", eingabe = "Preis 0 EUR",
            erwartet = "Korrekturhinweis, alter Stand bleibt")
    void t14_preisNull() throws Exception {
        long id = legeTestrestaurantAn("T14");
        long versionVorher = restaurantVersion(id);

        MockHttpServletResponse antwort = aktualisieren(id, versionVorher, "Mo-So 11:00-22:00", Map.of(
                "angebote[0].bezeichnung", "Linsen-Dal",
                "angebote[0].ernaehrungsart", "VEGAN",
                "angebote[0].preis", "0"));

        assertThat(antwort.getContentAsString()).contains("Preis muss groesser als 0,00 EUR sein");
        assertThat(aktuelleSpeisekarte(id).get("version")).isEqualTo(1);
        assertThat(preis(id, "Linsen-Dal")).isEqualByComparingTo("10.50");
        assertThat(restaurantVersion(id)).isEqualTo(versionVorher);

        NachweisProtokoll.tatsaechlich("T14", "Korrekturhinweis 'Preis muss groesser als 0,00 EUR sein', "
                + "Speisekarte weiter Version 1, Preis weiter 10.50");
        NachweisProtokoll.detail("T14", korrekturhinweise(antwort.getContentAsString()));
    }

    @Test
    @Testfall(id = "T15", ablauf = "SF04", eingabe = "Schliessung bestaetigt",
            erwartet = "nicht mehr in SF01 enthalten")
    void t15_schliessungBestaetigt() throws Exception {
        long id = legeTestrestaurantAn("T15");
        String name = jdbc.queryForObject("SELECT name FROM restaurant WHERE id = ?", String.class, id);
        assertThat(namenInSuche()).contains(name);

        // Without confirmation nothing happens
        mvc.perform(post("/datenpflege/{id}/schliessen", id).with(user(WIRT).roles("GASTRONOM")).with(csrf()))
                .andReturn();
        assertThat(namenInSuche()).contains(name);

        MockHttpServletResponse antwort = mvc.perform(post("/datenpflege/{id}/schliessen", id)
                        .param("bestaetigt", "true")
                        .with(user(WIRT).roles("GASTRONOM")).with(csrf()))
                .andReturn().getResponse();

        assertThat(antwort.getRedirectedUrl()).isEqualTo("/datenpflege");
        assertThat(jdbc.queryForObject("SELECT status FROM restaurant WHERE id = ?", String.class, id))
                .isEqualTo("GESCHLOSSEN");
        assertThat(namenInSuche()).doesNotContain(name);

        NachweisProtokoll.tatsaechlich("T15", "Ohne Bestaetigung keine Aenderung; nach Bestaetigung Status GESCHLOSSEN "
                + "und nicht mehr in SF01 enthalten");
    }

    @Test
    @Testfall(id = "T16", ablauf = "SF04", eingabe = "Mehrere Aenderungen (Name, Oeffnungszeiten, Preis) und ein Preis negativ",
            erwartet = "gesamte Aenderung zurueckgerollt")
    void t16_preisNegativGesamteAenderungZurueckgerollt() throws Exception {
        long id = legeTestrestaurantAn("T16");
        Map<String, Object> vorher = jdbc.queryForMap(
                "SELECT name, oeffnungszeiten, version FROM restaurant WHERE id = ?", id);

        MockHttpServletResponse antwort = mvc.perform(formular(post("/datenpflege/{id}", id), Map.of(
                        "name", "T16 Umbenannt",
                        "adresse", "Testweg " + id + ", 88045 Friedrichshafen",
                        "breite", "47.6560",
                        "laenge", "9.4810",
                        "oeffnungszeiten", "Mo-Fr 09:00-18:00",
                        "speisekarteBezeichnung", "Winterkarte",
                        "version", vorher.get("version").toString(),
                        "angebote[0].bezeichnung", "Linsen-Dal",
                        "angebote[0].ernaehrungsart", "VEGAN",
                        "angebote[0].preis", "12.00"), Map.of(
                        "angebote[1].bezeichnung", "Fehlerhaftes Gericht",
                        "angebote[1].ernaehrungsart", "VEGAN",
                        "angebote[1].preis", "-3.50")))
                .andReturn().getResponse();

        assertThat(antwort.getContentAsString()).contains("Preis muss groesser als 0,00 EUR sein");
        Map<String, Object> nachher = jdbc.queryForMap(
                "SELECT name, oeffnungszeiten, version FROM restaurant WHERE id = ?", id);
        assertThat(nachher).isEqualTo(vorher);
        assertThat(aktuelleSpeisekarte(id).get("bezeichnung")).isEqualTo("Standardkarte");
        assertThat(preis(id, "Linsen-Dal")).isEqualByComparingTo("10.50");

        // Additional proof on database level: if the database itself rejects a write in the middle of a
        // transaction (CHECK preis > 0), the changes made before are rolled back as well (A04)
        assertThatThrownBy(() -> transaktion.executeWithoutResult(status -> {
            jdbc.update("UPDATE restaurant SET name = 'T16 Zwischenstand' WHERE id = ?", id);
            jdbc.update("UPDATE essensangebot SET preis = -3.50 WHERE bezeichnung = 'Linsen-Dal' "
                    + "AND speisekarte_id IN (SELECT id FROM speisekarte WHERE restaurant_id = ?)", id);
        })).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT name FROM restaurant WHERE id = ?", String.class, id))
                .isEqualTo(vorher.get("name"));

        NachweisProtokoll.tatsaechlich("T16", "Korrekturhinweis, Name/Oeffnungszeiten/Version/Speisekarte/Preis unveraendert; "
                + "DB-Ebene: CHECK-Verletzung rollt vorheriges UPDATE in derselben Transaktion zurueck");
        NachweisProtokoll.detail("T16", "Zustand vorher = nachher: " + nachher + "\n" + korrekturhinweise(antwort.getContentAsString()));
    }

    @Test
    @Testfall(id = "Z03", ablauf = "S02", eingabe = "Anmeldung mit falschem und mit richtigem Passwort",
            erwartet = "Fehlermeldung bzw. Restaurant-Uebersicht")
    void z03_anmeldung() throws Exception {
        MockHttpServletResponse falsch = mvc.perform(formLogin("/datenpflege/anmeldung")
                .userParameter("email").passwordParam("passwort").user(WIRT).password("falsch")).andReturn().getResponse();
        MockHttpServletResponse richtig = mvc.perform(formLogin("/datenpflege/anmeldung")
                .userParameter("email").passwordParam("passwort").user(WIRT).password("menumatch")).andReturn().getResponse();
        MockHttpServletResponse ohneAnmeldung = mvc.perform(get("/datenpflege")).andReturn().getResponse();

        assertThat(falsch.getRedirectedUrl()).isEqualTo("/datenpflege/anmeldung?fehler");
        assertThat(richtig.getRedirectedUrl()).isEqualTo("/datenpflege");
        assertThat(ohneAnmeldung.getRedirectedUrl()).endsWith("/datenpflege/anmeldung");

        NachweisProtokoll.tatsaechlich("Z03", "falsch -> " + falsch.getRedirectedUrl() + ", richtig -> "
                + richtig.getRedirectedUrl() + ", ohne Anmeldung -> " + ohneAnmeldung.getRedirectedUrl());
    }

    @Test
    @Testfall(id = "Z04", ablauf = "S02", eingabe = "Gastronom B oeffnet Restaurant von Gastronom A",
            erwartet = "Zugriff verweigert (403)")
    void z04_fremdesRestaurant() throws Exception {
        long id = legeTestrestaurantAn("Z04");

        int lesen = mvc.perform(get("/datenpflege/{id}", id).with(user(KOCH).roles("GASTRONOM")))
                .andReturn().getResponse().getStatus();
        int schliessen = mvc.perform(post("/datenpflege/{id}/schliessen", id).param("bestaetigt", "true")
                        .with(user(KOCH).roles("GASTRONOM")).with(csrf()))
                .andReturn().getResponse().getStatus();

        assertThat(lesen).isEqualTo(403);
        assertThat(schliessen).isEqualTo(403);
        assertThat(jdbc.queryForObject("SELECT status FROM restaurant WHERE id = ?", String.class, id)).isEqualTo("AKTIV");

        NachweisProtokoll.tatsaechlich("Z04", "Lesen HTTP " + lesen + ", Schliessen HTTP " + schliessen + ", Status weiter AKTIV");
    }

    @Test
    @Testfall(id = "Z05", ablauf = "SF04", eingabe = "Zwei Bearbeitungen mit demselben Ausgangsstand (Mehrbenutzerbetrieb)",
            erwartet = "erste gespeichert, zweite abgelehnt")
    void z05_gleichzeitigeBearbeitung() throws Exception {
        long id = legeTestrestaurantAn("Z05");
        long ausgangsversion = restaurantVersion(id);
        Map<String, String> angebot = Map.of(
                "angebote[0].bezeichnung", "Linsen-Dal",
                "angebote[0].ernaehrungsart", "VEGAN",
                "angebote[0].preis", "10.90");

        MockHttpServletResponse erste = aktualisieren(id, ausgangsversion, "Mo-So 10:00-22:00", angebot);
        MockHttpServletResponse zweite = aktualisieren(id, ausgangsversion, "Mo-So 12:00-20:00", angebot);

        assertThat(erste.getRedirectedUrl()).isEqualTo("/datenpflege");
        assertThat(zweite.getContentAsString()).contains("zwischenzeitlich geaendert");
        assertThat(jdbc.queryForObject("SELECT oeffnungszeiten FROM restaurant WHERE id = ?", String.class, id))
                .isEqualTo("Mo-So 10:00-22:00");

        NachweisProtokoll.tatsaechlich("Z05", "Erste Aenderung gespeichert, zweite mit Hinweis 'zwischenzeitlich geaendert' abgelehnt");
    }

    // ---- helpers ----

    /** Creates a restaurant of Gastronom "wirt" 130 m north east of the search position with one dish. */
    private long legeTestrestaurantAn(String prefix) throws Exception {
        String name = prefix + " Testlokal " + ZAEHLER.incrementAndGet();
        MockHttpServletResponse antwort = anlegen(name, "Testweg " + name + ", 88045 Friedrichshafen",
                "Mo-So 11:00-22:00", Map.of(
                        "angebote[0].bezeichnung", "Linsen-Dal",
                        "angebote[0].ernaehrungsart", "VEGAN",
                        "angebote[0].preis", "10.50",
                        "angebote[0].allergenangabeVollstaendig", "true"));
        assertThat(antwort.getRedirectedUrl()).isEqualTo("/datenpflege");
        Long id = jdbc.queryForObject("SELECT id FROM restaurant WHERE name = ?", Long.class, name);
        // Keep the address stable for later updates
        jdbc.update("UPDATE restaurant SET adresse = ? WHERE id = ?", "Testweg " + id + ", 88045 Friedrichshafen", id);
        return id;
    }

    private MockHttpServletResponse anlegen(String name, String adresse, String oeffnungszeiten,
                                            Map<String, String> angebote) throws Exception {
        MvcResult ergebnis = mvc.perform(formular(post("/datenpflege/neu"), Map.of(
                        "name", name,
                        "adresse", adresse,
                        "breite", "47.6560",
                        "laenge", "9.4810",
                        "oeffnungszeiten", oeffnungszeiten,
                        "speisekarteBezeichnung", "Standardkarte"), angebote))
                .andReturn();
        letzteFlashMap = ergebnis.getFlashMap();
        return ergebnis.getResponse();
    }

    private MockHttpServletResponse aktualisieren(long id, long version, String oeffnungszeiten,
                                                  Map<String, String> angebote) throws Exception {
        String name = jdbc.queryForObject("SELECT name FROM restaurant WHERE id = ?", String.class, id);
        String adresse = jdbc.queryForObject("SELECT adresse FROM restaurant WHERE id = ?", String.class, id);
        MvcResult ergebnis = mvc.perform(formular(post("/datenpflege/{id}", id), Map.of(
                        "name", name,
                        "adresse", adresse,
                        "breite", "47.6560",
                        "laenge", "9.4810",
                        "oeffnungszeiten", oeffnungszeiten,
                        "speisekarteBezeichnung", "Standardkarte",
                        "version", Long.toString(version)), angebote))
                .andReturn();
        letzteFlashMap = ergebnis.getFlashMap();
        return ergebnis.getResponse();
    }

    /** Builds a form POST of a logged in Gastronom "wirt" including the CSRF token. */
    private static MockHttpServletRequestBuilder formular(MockHttpServletRequestBuilder anfrage,
                                                          Map<String, String> felder, Map<String, String> angebote) {
        anfrage.with(user(WIRT).roles("GASTRONOM")).with(csrf());
        felder.forEach(anfrage::param);
        angebote.forEach(anfrage::param);
        return anfrage;
    }

    private int anzahlRestaurants(String name) {
        Integer anzahl = jdbc.queryForObject("SELECT count(*) FROM restaurant WHERE name = ?", Integer.class, name);
        return anzahl == null ? 0 : anzahl;
    }

    private long restaurantVersion(long id) {
        return jdbc.queryForObject("SELECT version FROM restaurant WHERE id = ?", Long.class, id);
    }

    private Map<String, Object> aktuelleSpeisekarte(long id) {
        return jdbc.queryForMap("SELECT bezeichnung, version FROM speisekarte WHERE restaurant_id = ? AND aktuell", id);
    }

    private BigDecimal preis(long restaurantId, String gericht) {
        return jdbc.queryForObject("""
                SELECT e.preis FROM essensangebot e JOIN speisekarte s ON s.id = e.speisekarte_id
                WHERE s.restaurant_id = ? AND s.aktuell AND e.bezeichnung = ?
                """, BigDecimal.class, restaurantId, gericht);
    }

    private List<String> namenInSuche() {
        Suchergebnis suche = sucheService.sucheEssensangebote(new SuchanfrageDto(
                new Standort(47.6550, 9.4800), 30.0, new SuchfilterDto(null, null, null, null, null, null)));
        return suche.treffer().stream().map(t -> t.restaurant().name()).toList();
    }

    private static String korrekturhinweise(String html) {
        int start = html.indexOf("id=\"korrekturhinweise\"");
        if (start < 0) {
            return "(keine Korrekturhinweise im HTML)";
        }
        int inhalt = html.indexOf('>', start) + 1;
        int ende = html.indexOf("</div>", inhalt);
        return html.substring(inhalt, ende).replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }
}
