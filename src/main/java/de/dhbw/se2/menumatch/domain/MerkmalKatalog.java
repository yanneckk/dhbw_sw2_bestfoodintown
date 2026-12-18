package de.dhbw.se2.menumatch.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Read access to the fixed feature catalogue (Merkmalskatalog).
 * The catalogue is agreed with the Basis-App team and does not change at runtime.
 */
@Component
public class MerkmalKatalog {

    private final JdbcTemplate jdbc;
    private volatile Map<String, String> codeZuBezeichnung;

    public MerkmalKatalog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Returns code -> display name, ordered by category and name. */
    public Map<String, String> alle() {
        Map<String, String> geladen = codeZuBezeichnung;
        if (geladen == null) {
            Map<String, String> werte = new LinkedHashMap<>();
            jdbc.query("SELECT code, bezeichnung, kategorie FROM merkmal ORDER BY kategorie, bezeichnung",
                    rs -> {
                        werte.put(rs.getString("code"), rs.getString("kategorie") + ": " + rs.getString("bezeichnung"));
                    });
            geladen = Collections.unmodifiableMap(werte);
            codeZuBezeichnung = geladen;
        }
        return geladen;
    }

    public boolean enthaeltAlle(Set<String> codes) {
        return alle().keySet().containsAll(codes);
    }
}
