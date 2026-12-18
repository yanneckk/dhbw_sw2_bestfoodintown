package de.dhbw.se2.menumatch.datenpflege;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;

/**
 * Prototyp 3 - SF03 (anlegen) and SF04 (aktualisieren, schliessen) with SF05 as included validation.
 * Every operation runs in exactly one database transaction: either all changes are stored or none (A04).
 */
@Service
public class DatenpflegeService {

    private final GastronomRepository gastronomRepository;
    private final RestaurantRepository restaurantRepository;
    private final AngabenPruefung angabenPruefung;
    private final EntityManager entityManager;

    public DatenpflegeService(GastronomRepository gastronomRepository, RestaurantRepository restaurantRepository,
                              AngabenPruefung angabenPruefung, EntityManager entityManager) {
        this.gastronomRepository = gastronomRepository;
        this.restaurantRepository = restaurantRepository;
        this.angabenPruefung = angabenPruefung;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<Restaurant> eigeneRestaurants(String email) {
        Gastronom gastronom = gastronom(email);
        List<Restaurant> restaurants = restaurantRepository.findByGastronomIdOrderByName(gastronom.getId());
        // Initialise the menus for the overview while the transaction is open
        restaurants.forEach(r -> r.aktuelleSpeisekarte().ifPresent(k -> k.getAngebote().size()));
        return restaurants;
    }

    @Transactional(readOnly = true)
    public RestaurantFormular formularFuer(String email, long restaurantId) {
        return RestaurantFormular.aus(eigenesRestaurant(email, restaurantId));
    }

    @Transactional(readOnly = true)
    public Restaurant eigenesRestaurantLesen(String email, long restaurantId) {
        return eigenesRestaurant(email, restaurantId);
    }

    /** SF03: create restaurant with menu and dishes; visible in the search right after commit. */
    @Transactional
    public Pruefergebnis anlegen(String email, RestaurantFormular formular) {
        Gastronom gastronom = gastronom(email);
        Pruefergebnis pruefung = angabenPruefung.pruefe(formular, null);
        if (!pruefung.istGueltig()) {
            throw new PruefungFehlgeschlagenException(pruefung);
        }
        Restaurant restaurant = new Restaurant(gastronom);
        restaurant.uebernehmeGrunddaten(formular.getName().trim(), formular.getAdresse().trim(),
                formular.getBreite(), formular.getLaenge(), formular.getOeffnungszeiten().trim());
        Speisekarte karte = restaurant.neueSpeisekartenVersion(formular.getSpeisekarteBezeichnung().trim());
        formular.ausgefuellteAngebote().forEach(a -> karte.fuegeHinzu(alsEssensangebot(a)));
        restaurantRepository.save(restaurant);
        return pruefung;
    }

    /**
     * SF04: update base data and create a new menu version. If mandatory data is missing or invalid
     * (e.g. price &lt;= 0) nothing is overwritten and the previous state stays.
     */
    @Transactional
    public Pruefergebnis aktualisieren(String email, long restaurantId, RestaurantFormular formular) {
        Restaurant restaurant = eigenesRestaurant(email, restaurantId);
        if (formular.getVersion() == null || formular.getVersion() != restaurant.getVersion()) {
            throw PruefungFehlgeschlagenException.mitHinweis(
                    "Das Restaurant wurde zwischenzeitlich geaendert. Bitte neu laden und erneut bearbeiten.");
        }
        Pruefergebnis pruefung = angabenPruefung.pruefe(formular, restaurant.getId());
        if (!pruefung.istGueltig()) {
            throw new PruefungFehlgeschlagenException(pruefung);
        }

        restaurant.uebernehmeGrunddaten(formular.getName().trim(), formular.getAdresse().trim(),
                formular.getBreite(), formular.getLaenge(), formular.getOeffnungszeiten().trim());
        // The previous menu version must be deactivated in the database before the new one is inserted
        restaurant.deaktiviereAktuelleSpeisekarte();
        entityManager.flush();
        Speisekarte karte = restaurant.neueSpeisekartenVersion(formular.getSpeisekarteBezeichnung().trim());
        formular.ausgefuellteAngebote().forEach(a -> karte.fuegeHinzu(alsEssensangebot(a)));
        // A menu change must also increase the restaurant version so that concurrent edits are detected
        entityManager.lock(restaurant, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        return pruefung;
    }

    /** SF04: permanent closure, only after explicit confirmation. */
    @Transactional
    public void schliessen(String email, long restaurantId, boolean bestaetigt) {
        Restaurant restaurant = eigenesRestaurant(email, restaurantId);
        if (!bestaetigt) {
            throw PruefungFehlgeschlagenException.mitHinweis("Die Schliessung muss ausdruecklich bestaetigt werden");
        }
        restaurant.schliessen();
    }

    private Restaurant eigenesRestaurant(String email, long restaurantId) {
        Gastronom gastronom = gastronom(email);
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new AccessDeniedException("Restaurant nicht gefunden"));
        if (!gastronom.darfAendern(restaurant)) {
            throw new AccessDeniedException("Kein Zugriff auf fremde Restaurants");
        }
        return restaurant;
    }

    private Gastronom gastronom(String email) {
        return gastronomRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccessDeniedException("Unbekannter Gastronom"));
    }

    private static Essensangebot alsEssensangebot(AngebotFormular formular) {
        Set<Allergen> allergene = formular.getAllergene().stream()
                .map(Allergen::vonCode)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Allergen.class)));
        Set<String> merkmale = new LinkedHashSet<>(formular.getMerkmale());
        String beschreibung = formular.getBeschreibung() == null || formular.getBeschreibung().isBlank()
                ? null : formular.getBeschreibung().trim();
        return new Essensangebot(formular.getBezeichnung().trim(), beschreibung, formular.getPreis(),
                Ernaehrungsart.vonCode(formular.getErnaehrungsart()), formular.isAllergenangabeVollstaendig(),
                allergene, merkmale);
    }
}
