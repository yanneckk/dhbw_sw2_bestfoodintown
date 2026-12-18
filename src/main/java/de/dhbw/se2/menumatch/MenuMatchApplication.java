package de.dhbw.se2.menumatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MenuMatch feasibility prototypes.
 * <ul>
 *   <li>Prototyp 1 (package {@code suche}): SF01 search with PostGIS geo query, REST/JSON interface S01</li>
 *   <li>Prototyp 2 (package {@code weg}): SF02 route calculation via self-hosted GraphHopper (S03)</li>
 *   <li>Prototyp 3 (package {@code datenpflege}): SF03/SF04/SF05 data maintenance with Spring Security,
 *       Thymeleaf and database transactions (S02)</li>
 * </ul>
 * Parts of this code were generated with AI support (see README, section "KI-Kennzeichnung").
 */
@SpringBootApplication
public class MenuMatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(MenuMatchApplication.class, args);
    }
}
