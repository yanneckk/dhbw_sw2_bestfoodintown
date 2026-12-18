package de.dhbw.se2.menumatch.datenpflege;

import java.util.List;

/**
 * Thrown inside the transaction if SF05 rejects the input or a concurrent change was detected.
 * As a RuntimeException it rolls back the whole transaction: nothing is stored half way (A04).
 */
public class PruefungFehlgeschlagenException extends RuntimeException {

    private final transient Pruefergebnis pruefergebnis;

    public PruefungFehlgeschlagenException(Pruefergebnis pruefergebnis) {
        super(String.join("; ", pruefergebnis.korrekturhinweise()));
        this.pruefergebnis = pruefergebnis;
    }

    public static PruefungFehlgeschlagenException mitHinweis(String hinweis) {
        return new PruefungFehlgeschlagenException(new Pruefergebnis(List.of(hinweis), false, List.of()));
    }

    public Pruefergebnis getPruefergebnis() {
        return pruefergebnis;
    }
}
