package de.dhbw.se2.menumatch.weg;

import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Wegart;

/**
 * Interface S03 to the external map service (adapter pattern, decision E04).
 * The concrete provider (GraphHopper, fallback OSRM) can be exchanged without changing SF02.
 */
public interface KartendienstSchnittstelle {

    /** UML operation berechne_weg(start, ziel, wegart): Routendaten. */
    Routendaten berechneWeg(Standort start, Standort ziel, Wegart wegart);
}
