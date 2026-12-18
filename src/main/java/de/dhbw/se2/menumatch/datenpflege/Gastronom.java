package de.dhbw.se2.menumatch.datenpflege;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Fachklasse Gastronom: maintains own restaurants, identified by a unique email address. */
@Entity
@Table(name = "gastronom")
public class Gastronom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "passwort_hash", nullable = false, length = 100)
    private String passwortHash;

    protected Gastronom() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    /** UML operation darf_aendern(r: Restaurant): only own restaurants may be changed. */
    public boolean darfAendern(Restaurant restaurant) {
        return restaurant.getGastronom().getId().equals(id);
    }
}
