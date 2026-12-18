package de.dhbw.se2.menumatch.suche;

import de.dhbw.se2.menumatch.domain.Standort;

/**
 * Request of operation suche_essensangebote (interface S01).
 * The location is sent in the request body (POST) so that it does not appear in URLs or access logs.
 *
 * @param standort      current position of the user
 * @param blickrichtung compass heading of the smartphone in degrees (0 = north, clockwise), null if not available
 * @param filter        search filter, may be empty but must be present
 */
public record SuchanfrageDto(Standort standort, Double blickrichtung, SuchfilterDto filter) {
}
