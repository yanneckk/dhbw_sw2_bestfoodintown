package de.dhbw.se2.menumatch.datenpflege;

import java.security.Principal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.dhbw.se2.menumatch.domain.Allergen;
import de.dhbw.se2.menumatch.domain.Ernaehrungsart;
import de.dhbw.se2.menumatch.domain.MerkmalKatalog;

/**
 * Interface S02 (GastronomDatenpflege): server side rendered dialogs following the dialog flow of figure 9:
 * Anmeldung -> Restaurant-Uebersicht -> Restaurant anlegen (SF03) / bearbeiten (SF04) -> Schliessung bestaetigen.
 */
@Controller
@RequestMapping("/datenpflege")
public class DatenpflegeController {

    private final DatenpflegeService service;
    private final MerkmalKatalog merkmalKatalog;

    public DatenpflegeController(DatenpflegeService service, MerkmalKatalog merkmalKatalog) {
        this.service = service;
        this.merkmalKatalog = merkmalKatalog;
    }

    @GetMapping("/anmeldung")
    public String anmeldung() {
        return "anmeldung";
    }

    @GetMapping
    public String uebersicht(Principal principal, Model model) {
        model.addAttribute("restaurants", service.eigeneRestaurants(principal.getName()));
        model.addAttribute("gastronom", principal.getName());
        return "uebersicht";
    }

    // ---- SF03: Restaurant anlegen ----

    @GetMapping("/neu")
    public String neu(Model model) {
        return formularAnzeigen(model, RestaurantFormular.leer(), null, List.of());
    }

    @PostMapping("/neu")
    public String anlegen(@ModelAttribute("formular") RestaurantFormular formular, BindingResult bindung,
                          @RequestParam(name = "weitereZeile", required = false) String weitereZeile,
                          Principal principal, Model model, RedirectAttributes redirect) {
        if (weitereZeile != null) {
            formular.getAngebote().add(new AngebotFormular());
            return formularAnzeigen(model, formular, null, List.of());
        }
        if (bindung.hasErrors()) {
            return formularAnzeigen(model, formular, null, eingabefehler(bindung));
        }
        try {
            Pruefergebnis ergebnis = service.anlegen(principal.getName(), formular);
            redirect.addFlashAttribute("meldung", "Restaurant '" + formular.getName().trim()
                    + "' wurde angelegt und ist ab sofort in der Suche sichtbar.");
            redirect.addFlashAttribute("hinweise", ergebnis.hinweise());
            return "redirect:/datenpflege";
        } catch (PruefungFehlgeschlagenException e) {
            return formularAnzeigen(model, formular, null, korrekturhinweise(e.getPruefergebnis()));
        }
    }

    // ---- SF04: Restaurant und Speisekarte bearbeiten ----

    @GetMapping("/{id}")
    public String bearbeiten(@PathVariable long id, Principal principal, Model model) {
        return formularAnzeigen(model, service.formularFuer(principal.getName(), id), id, List.of());
    }

    @PostMapping("/{id}")
    public String aktualisieren(@PathVariable long id, @ModelAttribute("formular") RestaurantFormular formular,
                                BindingResult bindung,
                                @RequestParam(name = "weitereZeile", required = false) String weitereZeile,
                                Principal principal, Model model, RedirectAttributes redirect) {
        if (weitereZeile != null) {
            formular.getAngebote().add(new AngebotFormular());
            return formularAnzeigen(model, formular, id, List.of());
        }
        if (bindung.hasErrors()) {
            return formularAnzeigen(model, formular, id, eingabefehler(bindung));
        }
        try {
            Pruefergebnis ergebnis = service.aktualisieren(principal.getName(), id, formular);
            redirect.addFlashAttribute("meldung", "Aenderungen an '" + formular.getName().trim()
                    + "' wurden gespeichert (neue Speisekartenversion).");
            redirect.addFlashAttribute("hinweise", ergebnis.hinweise());
            return "redirect:/datenpflege";
        } catch (PruefungFehlgeschlagenException e) {
            return formularAnzeigen(model, formular, id, korrekturhinweise(e.getPruefergebnis()));
        }
    }

    // ---- SF04: Schliessung bestaetigen ----

    @GetMapping("/{id}/schliessen")
    public String schliessungBestaetigen(@PathVariable long id, Principal principal, Model model) {
        model.addAttribute("restaurant", service.eigenesRestaurantLesen(principal.getName(), id));
        return "schliessung";
    }

    @PostMapping("/{id}/schliessen")
    public String schliessen(@PathVariable long id,
                             @RequestParam(name = "bestaetigt", defaultValue = "false") boolean bestaetigt,
                             Principal principal, Model model, RedirectAttributes redirect) {
        try {
            service.schliessen(principal.getName(), id, bestaetigt);
            redirect.addFlashAttribute("meldung", "Das Restaurant wurde dauerhaft geschlossen und aus der Suche entfernt.");
            return "redirect:/datenpflege";
        } catch (PruefungFehlgeschlagenException e) {
            model.addAttribute("restaurant", service.eigenesRestaurantLesen(principal.getName(), id));
            model.addAttribute("korrekturhinweise", e.getPruefergebnis().korrekturhinweise());
            return "schliessung";
        }
    }

    private String formularAnzeigen(Model model, RestaurantFormular formular, Long restaurantId,
                                    List<String> korrekturhinweise) {
        model.addAttribute("formular", formular);
        model.addAttribute("restaurantId", restaurantId);
        model.addAttribute("korrekturhinweise", korrekturhinweise);
        model.addAttribute("ernaehrungsarten", Ernaehrungsart.values());
        model.addAttribute("allergene", Allergen.values());
        model.addAttribute("merkmale", merkmalKatalog.alle());
        return "restaurant-formular";
    }

    private static List<String> korrekturhinweise(Pruefergebnis ergebnis) {
        if (ergebnis.duplikat()) {
            return java.util.stream.Stream.concat(
                    java.util.stream.Stream.of("Ein Restaurant mit diesem Namen und dieser Adresse existiert bereits. "
                            + "Es wurde kein zweiter Eintrag angelegt."),
                    ergebnis.korrekturhinweise().stream()).toList();
        }
        return ergebnis.korrekturhinweise();
    }

    /** Type conversion errors (e.g. text in the price field) are shown as correction hints. */
    private static List<String> eingabefehler(BindingResult bindung) {
        return bindung.getFieldErrors().stream()
                .map(f -> "Ungueltiger Wert im Feld '" + f.getField() + "': " + f.getRejectedValue())
                .toList();
    }
}
