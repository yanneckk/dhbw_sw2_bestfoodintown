package de.dhbw.se2.menumatch.weg;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import de.dhbw.se2.menumatch.domain.Wegestatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Interface S01 (BasisAppSchnittstelle), operation ermittle_weg. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "S01 BasisAppSchnittstelle")
public class WegController {

    private final WegService wegService;

    public WegController(WegService wegService) {
        this.wegService = wegService;
    }

    @Operation(summary = "SF02 - Lauf- oder Fahrweg zum ausgewaehlten Restaurant ermitteln")
    @PostMapping("/weg")
    public Wegeergebnis ermittleWeg(@RequestBody WeganfrageDto anfrage) {
        return wegService.ermittleWeg(anfrage);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Wegeergebnis> ungueltigeEingabe(HttpMessageNotReadableException fehler) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Wegeergebnis.ohneWeg(
                Wegestatus.EINGABEDATEN_UNVOLLSTAENDIG, "Anfrage nicht lesbar oder unbekannter Wert"));
    }

    /** Technical failure of the map service is reported as 503, not as a functional end state. */
    @ExceptionHandler(KartendienstNichtErreichbarException.class)
    public ResponseEntity<Wegeergebnis> kartendienstNichtErreichbar(KartendienstNichtErreichbarException fehler) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Wegeergebnis.ohneWeg(
                Wegestatus.KEIN_WEG_GEFUNDEN, "Kartendienst voruebergehend nicht erreichbar"));
    }
}
