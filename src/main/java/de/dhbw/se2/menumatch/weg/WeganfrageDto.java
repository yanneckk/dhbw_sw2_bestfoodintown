package de.dhbw.se2.menumatch.weg;

import java.util.UUID;

import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Wegart;

/**
 * Request of operation ermittle_weg (interface S01).
 *
 * @param start             start position of the user
 * @param restaurantKennung identifier of the selected restaurant (from the search result)
 * @param wegart            laufweg or fahrweg
 */
public record WeganfrageDto(Standort start, UUID restaurantKennung, Wegart wegart) {
}
