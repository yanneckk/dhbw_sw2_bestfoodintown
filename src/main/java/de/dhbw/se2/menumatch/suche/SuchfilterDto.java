package de.dhbw.se2.menumatch.suche;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;

/**
 * Search filter (Fachklasse Suchfilter). Criteria that are not set do not restrict the search.
 *
 * @param preisMin       lower price limit in EUR or null
 * @param preisMax       upper price limit in EUR or null
 * @param ernaehrungsart diet type or null
 * @param allergien      allergens the user must avoid
 * @param vorlieben      preferred feature codes; if set, at least one must match
 * @param abneigungen    disliked feature codes; none may match
 */
public record SuchfilterDto(
        BigDecimal preisMin,
        BigDecimal preisMax,
        Ernaehrungsart ernaehrungsart,
        Set<Allergen> allergien,
        Set<String> vorlieben,
        Set<String> abneigungen) {

    public SuchfilterDto {
        allergien = allergien == null ? Set.of() : Set.copyOf(allergien);
        // Feature codes are compared case-insensitively against the catalogue (stored in upper case)
        vorlieben = normalisiere(vorlieben);
        abneigungen = normalisiere(abneigungen);
    }

    private static Set<String> normalisiere(Set<String> codes) {
        if (codes == null) {
            return Set.of();
        }
        return codes.stream().map(c -> c.trim().toUpperCase()).collect(Collectors.toUnmodifiableSet());
    }
}
