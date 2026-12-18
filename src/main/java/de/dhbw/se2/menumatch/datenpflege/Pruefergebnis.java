package de.dhbw.se2.menumatch.datenpflege;

import java.util.List;

/**
 * Result of SF05 (UML: valid incl. hints, duplicate or correction hint). SF05 itself stores nothing.
 *
 * @param korrekturhinweise missing or invalid mandatory data; if not empty nothing is saved
 * @param duplikat          name and address already exist
 * @param hinweise          non-blocking hints (missing price or allergen data)
 */
public record Pruefergebnis(List<String> korrekturhinweise, boolean duplikat, List<String> hinweise) {

    public boolean istGueltig() {
        return korrekturhinweise.isEmpty() && !duplikat;
    }
}
