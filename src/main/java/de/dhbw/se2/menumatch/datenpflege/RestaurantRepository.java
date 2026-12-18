package de.dhbw.se2.menumatch.datenpflege;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    /** Only the restaurants of the logged in Gastronom (overview dialog). */
    List<Restaurant> findByGastronomIdOrderByName(Long gastronomId);

    /** Uniqueness of name and address, ignoring case and surrounding spaces (SF05). */
    @Query("""
            SELECT count(r) > 0 FROM Restaurant r
            WHERE lower(trim(r.name)) = lower(trim(:name))
              AND lower(trim(r.adresse)) = lower(trim(:adresse))
              AND (:ausgenommeneId IS NULL OR r.id <> :ausgenommeneId)
            """)
    boolean existiertMitNameUndAdresse(@Param("name") String name, @Param("adresse") String adresse,
                                       @Param("ausgenommeneId") Long ausgenommeneId);
}
