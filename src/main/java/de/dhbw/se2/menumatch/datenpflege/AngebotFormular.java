package de.dhbw.se2.menumatch.datenpflege;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import de.dhbw.se2.menumatch.domain.Allergen;

/** One dish row in the menu form. */
public class AngebotFormular {

    private String bezeichnung;
    private String beschreibung;
    private BigDecimal preis;
    private String ernaehrungsart;
    private boolean allergenangabeVollstaendig;
    private List<String> allergene = new ArrayList<>();
    private List<String> merkmale = new ArrayList<>();

    static AngebotFormular aus(Essensangebot angebot) {
        AngebotFormular formular = new AngebotFormular();
        formular.bezeichnung = angebot.getBezeichnung();
        formular.beschreibung = angebot.getBeschreibung();
        formular.preis = angebot.getPreis();
        formular.ernaehrungsart = angebot.getErnaehrungsart().name();
        formular.allergenangabeVollstaendig = angebot.isAllergenangabeVollstaendig();
        formular.allergene = angebot.getAllergene().stream().map(Allergen::name).toList();
        formular.merkmale = new ArrayList<>(angebot.getMerkmale());
        return formular;
    }

    boolean istLeer() {
        return istLeer(bezeichnung) && istLeer(beschreibung) && preis == null && istLeer(ernaehrungsart)
                && allergene.isEmpty() && merkmale.isEmpty();
    }

    private static boolean istLeer(String text) {
        return text == null || text.isBlank();
    }

    public String getBezeichnung() {
        return bezeichnung;
    }

    public void setBezeichnung(String bezeichnung) {
        this.bezeichnung = bezeichnung;
    }

    public String getBeschreibung() {
        return beschreibung;
    }

    public void setBeschreibung(String beschreibung) {
        this.beschreibung = beschreibung;
    }

    public BigDecimal getPreis() {
        return preis;
    }

    public void setPreis(BigDecimal preis) {
        this.preis = preis;
    }

    public String getErnaehrungsart() {
        return ernaehrungsart;
    }

    public void setErnaehrungsart(String ernaehrungsart) {
        this.ernaehrungsart = ernaehrungsart;
    }

    public boolean isAllergenangabeVollstaendig() {
        return allergenangabeVollstaendig;
    }

    public void setAllergenangabeVollstaendig(boolean allergenangabeVollstaendig) {
        this.allergenangabeVollstaendig = allergenangabeVollstaendig;
    }

    public List<String> getAllergene() {
        return allergene;
    }

    public void setAllergene(List<String> allergene) {
        this.allergene = allergene == null ? new ArrayList<>() : new ArrayList<>(allergene);
    }

    public List<String> getMerkmale() {
        return merkmale;
    }

    public void setMerkmale(List<String> merkmale) {
        this.merkmale = merkmale == null ? new ArrayList<>() : new ArrayList<>(merkmale);
    }
}
