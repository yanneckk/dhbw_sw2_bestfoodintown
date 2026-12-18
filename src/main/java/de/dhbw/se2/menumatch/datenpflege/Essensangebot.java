package de.dhbw.se2.menumatch.datenpflege;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;

/** Fachklasse Essensangebot: a single filterable dish. */
@Entity
@Table(name = "essensangebot")
public class Essensangebot {

    public static final String HINWEIS_PREIS_FEHLT = "Preis nicht angegeben";
    public static final String HINWEIS_ALLERGENE_UNVOLLSTAENDIG = "Allergenangaben unvollstaendig";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "speisekarte_id")
    private Speisekarte speisekarte;

    @Column(nullable = false, length = 100)
    private String bezeichnung;

    @Column(length = 500)
    private String beschreibung;

    @Column(precision = 8, scale = 2)
    private BigDecimal preis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Ernaehrungsart ernaehrungsart;

    @Column(name = "allergenangabe_vollstaendig", nullable = false)
    private boolean allergenangabeVollstaendig;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "essensangebot_allergen", joinColumns = @JoinColumn(name = "essensangebot_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "allergen", length = 30)
    private Set<Allergen> allergene = EnumSet.noneOf(Allergen.class);

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "essensangebot_merkmal", joinColumns = @JoinColumn(name = "essensangebot_id"))
    @Column(name = "merkmal_code", length = 40)
    private Set<String> merkmale = new LinkedHashSet<>();

    protected Essensangebot() {
    }

    public Essensangebot(String bezeichnung, String beschreibung, BigDecimal preis, Ernaehrungsart ernaehrungsart,
                         boolean allergenangabeVollstaendig, Set<Allergen> allergene, Set<String> merkmale) {
        this.bezeichnung = bezeichnung;
        this.beschreibung = beschreibung;
        this.preis = preis;
        this.ernaehrungsart = ernaehrungsart;
        this.allergenangabeVollstaendig = allergenangabeVollstaendig;
        this.allergene = allergene.isEmpty() ? EnumSet.noneOf(Allergen.class) : EnumSet.copyOf(allergene);
        this.merkmale = new LinkedHashSet<>(merkmale);
    }

    void zuordnen(Speisekarte speisekarte) {
        this.speisekarte = speisekarte;
    }

    /** UML operation hinweise(): hint flag for missing price or incomplete allergen data. */
    public List<String> hinweise() {
        List<String> hinweise = new ArrayList<>();
        if (preis == null) {
            hinweise.add(HINWEIS_PREIS_FEHLT);
        }
        if (!allergenangabeVollstaendig) {
            hinweise.add(HINWEIS_ALLERGENE_UNVOLLSTAENDIG);
        }
        return hinweise;
    }

    public Long getId() {
        return id;
    }

    public String getBezeichnung() {
        return bezeichnung;
    }

    public String getBeschreibung() {
        return beschreibung;
    }

    public BigDecimal getPreis() {
        return preis;
    }

    public Ernaehrungsart getErnaehrungsart() {
        return ernaehrungsart;
    }

    public boolean isAllergenangabeVollstaendig() {
        return allergenangabeVollstaendig;
    }

    public Set<Allergen> getAllergene() {
        return allergene;
    }

    public Set<String> getMerkmale() {
        return merkmale;
    }
}
