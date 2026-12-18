package de.dhbw.se2.menumatch.suche;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.dhbw.se2.menumatch.domain.Suchstatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Interface S01 (BasisAppSchnittstelle), operation suche_essensangebote.
 * REST with JSON; POST keeps the user's location out of URLs and access logs (decision E01).
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "S01 BasisAppSchnittstelle")
public class SucheController {

    private final SucheService sucheService;

    public SucheController(SucheService sucheService) {
        this.sucheService = sucheService;
    }

    @Operation(summary = "SF01 - Passende Essensangebote im Blickfeld ermitteln")
    @PostMapping("/suche")
    public Suchergebnis sucheEssensangebote(@RequestBody SuchanfrageDto anfrage) {
        return sucheService.sucheEssensangebote(anfrage);
    }

    /** Unknown enum values or malformed JSON are reported with the regular status model. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Suchergebnis> ungueltigeEingabe(HttpMessageNotReadableException fehler) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Suchergebnis.ohneTreffer(
                Suchstatus.EINGABEDATEN_UNVOLLSTAENDIG, "Anfrage nicht lesbar oder unbekannter Wert"));
    }
}
