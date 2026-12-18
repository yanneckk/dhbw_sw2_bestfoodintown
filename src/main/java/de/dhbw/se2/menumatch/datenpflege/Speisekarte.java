package de.dhbw.se2.menumatch.datenpflege;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Fachklasse Speisekarte: every save creates a new version, only the newest one is searched. */
@Entity
@Table(name = "speisekarte")
public class Speisekarte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    @Column(nullable = false, length = 100)
    private String bezeichnung;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false)
    private boolean aktuell = true;

    @OneToMany(mappedBy = "speisekarte", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Essensangebot> angebote = new ArrayList<>();

    protected Speisekarte() {
    }

    Speisekarte(Restaurant restaurant, String bezeichnung, int version) {
        this.restaurant = restaurant;
        this.bezeichnung = bezeichnung;
        this.version = version;
    }

    public void fuegeHinzu(Essensangebot angebot) {
        angebot.zuordnen(this);
        angebote.add(angebot);
    }

    void deaktivieren() {
        this.aktuell = false;
    }

    public Long getId() {
        return id;
    }

    public String getBezeichnung() {
        return bezeichnung;
    }

    public int getVersion() {
        return version;
    }

    public boolean isAktuell() {
        return aktuell;
    }

    public List<Essensangebot> getAngebote() {
        return angebote;
    }
}
