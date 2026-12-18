package de.dhbw.se2.menumatch.datenpflege;

import java.util.ArrayList;
import java.util.List;

/**
 * Form backing object of the dialogs "Restaurant anlegen / bearbeiten" (dialog specification 10.3.2).
 * Mutable on purpose so that Spring MVC can bind the HTML form fields including the dish rows.
 */
public class RestaurantFormular {

    private String name;
    private String adresse;
    private Double breite;
    private Double laenge;
    private String oeffnungszeiten;
    private String speisekarteBezeichnung = "Standardkarte";
    /** Version of the restaurant when the form was opened (optimistic locking, A06). */
    private Long version;
    private List<AngebotFormular> angebote = new ArrayList<>();

    public static RestaurantFormular leer() {
        RestaurantFormular formular = new RestaurantFormular();
        for (int i = 0; i < 3; i++) {
            formular.angebote.add(new AngebotFormular());
        }
        return formular;
    }

    public static RestaurantFormular aus(Restaurant restaurant) {
        RestaurantFormular formular = new RestaurantFormular();
        formular.name = restaurant.getName();
        formular.adresse = restaurant.getAdresse();
        formular.breite = restaurant.getBreite();
        formular.laenge = restaurant.getLaenge();
        formular.oeffnungszeiten = restaurant.getOeffnungszeiten();
        formular.version = restaurant.getVersion();
        restaurant.aktuelleSpeisekarte().ifPresent(karte -> {
            formular.speisekarteBezeichnung = karte.getBezeichnung();
            karte.getAngebote().forEach(a -> formular.angebote.add(AngebotFormular.aus(a)));
        });
        formular.angebote.add(new AngebotFormular());
        return formular;
    }

    /** Rows without any input are ignored (empty rows for new dishes). */
    public List<AngebotFormular> ausgefuellteAngebote() {
        return angebote.stream().filter(a -> !a.istLeer()).toList();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public Double getBreite() {
        return breite;
    }

    public void setBreite(Double breite) {
        this.breite = breite;
    }

    public Double getLaenge() {
        return laenge;
    }

    public void setLaenge(Double laenge) {
        this.laenge = laenge;
    }

    public String getOeffnungszeiten() {
        return oeffnungszeiten;
    }

    public void setOeffnungszeiten(String oeffnungszeiten) {
        this.oeffnungszeiten = oeffnungszeiten;
    }

    public String getSpeisekarteBezeichnung() {
        return speisekarteBezeichnung;
    }

    public void setSpeisekarteBezeichnung(String speisekarteBezeichnung) {
        this.speisekarteBezeichnung = speisekarteBezeichnung;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public List<AngebotFormular> getAngebote() {
        return angebote;
    }

    public void setAngebote(List<AngebotFormular> angebote) {
        this.angebote = angebote;
    }
}
