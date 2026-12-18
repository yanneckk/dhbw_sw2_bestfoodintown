package de.dhbw.se2.menumatch.datenpflege;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GastronomRepository extends JpaRepository<Gastronom, Long> {

    Optional<Gastronom> findByEmailIgnoreCase(String email);
}
