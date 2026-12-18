package de.dhbw.se2.menumatch.suche;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;
import de.dhbw.se2.menumatch.domain.Standort;

/**
 * Read only PostGIS queries for SF01 (Prototyp 1).
 * Distance and direction are calculated on the earth ellipsoid directly in the database
 * with a single query (decision E03).
 */
@Repository
public class GeoAbfrage {

    /**
     * Active restaurants with a non-empty current menu inside the range and inside the field of view.
     * The field of view is "heading +- half angle"; the angular difference is normalised to -180..180.
     */
    private static final String RESTAURANTS_IM_BLICKFELD = """
            WITH anfrage AS (
                SELECT ST_SetSRID(ST_MakePoint(:laenge, :breite), 4326)::geography AS punkt
            ), kandidaten AS (
                SELECT r.id, r.kennung, r.name, r.adresse, r.breite, r.laenge, r.oeffnungszeiten,
                       ST_Distance(r.standort, a.punkt)             AS entfernung,
                       degrees(ST_Azimuth(a.punkt, r.standort))     AS richtung
                FROM restaurant r
                CROSS JOIN anfrage a
                WHERE r.status = 'AKTIV'
                  AND ST_DWithin(r.standort, a.punkt, :reichweite)
                  AND EXISTS (SELECT 1
                              FROM speisekarte s
                              JOIN essensangebot e ON e.speisekarte_id = s.id
                              WHERE s.restaurant_id = r.id AND s.aktuell)
            )
            SELECT *
            FROM kandidaten
            WHERE richtung IS NULL
               OR abs(mod((richtung - :blickrichtung + 540)::numeric, 360) - 180) <= :halbesBlickfeld
            ORDER BY entfernung
            """;

    /** Dishes of the current menu version of the given restaurants, with allergens and features. */
    private static final String ANGEBOTE_DER_AKTUELLEN_SPEISEKARTE = """
            SELECT s.restaurant_id, e.id, e.bezeichnung, e.beschreibung, e.preis, e.ernaehrungsart,
                   e.allergenangabe_vollstaendig,
                   array_remove(array_agg(DISTINCT a.allergen), NULL)     AS allergene,
                   array_remove(array_agg(DISTINCT m.merkmal_code), NULL) AS merkmale
            FROM speisekarte s
            JOIN essensangebot e               ON e.speisekarte_id = s.id
            LEFT JOIN essensangebot_allergen a ON a.essensangebot_id = e.id
            LEFT JOIN essensangebot_merkmal m  ON m.essensangebot_id = e.id
            WHERE s.aktuell AND s.restaurant_id IN (:restaurantIds)
            GROUP BY s.restaurant_id, e.id
            ORDER BY e.id
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public GeoAbfrage(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<RestaurantImBlickfeld> restaurantsImBlickfeld(Standort standort, double blickrichtung,
                                                             double reichweiteMeter, double halbesBlickfeldGrad) {
        MapSqlParameterSource parameter = new MapSqlParameterSource()
                .addValue("breite", standort.breite())
                .addValue("laenge", standort.laenge())
                .addValue("blickrichtung", blickrichtung)
                .addValue("reichweite", reichweiteMeter)
                .addValue("halbesBlickfeld", halbesBlickfeldGrad);
        return jdbc.query(RESTAURANTS_IM_BLICKFELD, parameter, (rs, i) -> new RestaurantImBlickfeld(
                rs.getLong("id"),
                rs.getObject("kennung", UUID.class),
                rs.getString("name"),
                rs.getString("adresse"),
                new Standort(rs.getDouble("breite"), rs.getDouble("laenge")),
                rs.getString("oeffnungszeiten"),
                rs.getDouble("entfernung"),
                rs.getObject("richtung") == null ? 0.0 : rs.getDouble("richtung")));
    }

    public Map<Long, List<AngebotDaten>> angeboteDerAktuellenSpeisekarte(Collection<Long> restaurantIds) {
        if (restaurantIds.isEmpty()) {
            return Map.of();
        }
        List<AngebotDaten> angebote = jdbc.query(ANGEBOTE_DER_AKTUELLEN_SPEISEKARTE,
                new MapSqlParameterSource("restaurantIds", restaurantIds), (rs, i) -> new AngebotDaten(
                        rs.getLong("restaurant_id"),
                        rs.getString("bezeichnung"),
                        rs.getString("beschreibung"),
                        rs.getBigDecimal("preis"),
                        Ernaehrungsart.valueOf(rs.getString("ernaehrungsart")),
                        alsAllergene((String[]) rs.getArray("allergene").getArray()),
                        new LinkedHashSet<>(Arrays.asList((String[]) rs.getArray("merkmale").getArray())),
                        rs.getBoolean("allergenangabe_vollstaendig")));
        return angebote.stream().collect(Collectors.groupingBy(AngebotDaten::restaurantId));
    }

    private static Set<Allergen> alsAllergene(String[] werte) {
        Set<Allergen> allergene = EnumSet.noneOf(Allergen.class);
        for (String wert : werte) {
            allergene.add(Allergen.valueOf(wert));
        }
        return allergene;
    }

    /** Row of the field of view query. */
    public record RestaurantImBlickfeld(long id, UUID kennung, String name, String adresse, Standort standort,
                                        String oeffnungszeiten, double entfernungMeter, double richtungGrad) {
    }

    /** Dish data as stored, before filtering. */
    public record AngebotDaten(long restaurantId, String bezeichnung, String beschreibung, BigDecimal preis,
                               Ernaehrungsart ernaehrungsart, Set<Allergen> allergene, Set<String> merkmale,
                               boolean allergenangabeVollstaendig) {
    }
}
