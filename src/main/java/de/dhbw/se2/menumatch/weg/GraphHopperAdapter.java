package de.dhbw.se2.menumatch.weg;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import de.dhbw.se2.menumatch.domain.Standort;
import de.dhbw.se2.menumatch.domain.Wegart;

/**
 * Adapter for the self-hosted GraphHopper routing server (S03).
 * Calls GET /route of GraphHopper. Because the server runs on own infrastructure,
 * user locations are never transmitted to third parties (A03).
 */
@Component
public class GraphHopperAdapter implements KartendienstSchnittstelle {

    private static final Logger LOG = LoggerFactory.getLogger(GraphHopperAdapter.class);

    private final RestClient restClient;
    private final double maxAnbindungMeter;

    public GraphHopperAdapter(RestClient.Builder builder,
                              @Value("${menumatch.kartendienst.basis-url}") String basisUrl,
                              @Value("${menumatch.kartendienst.max-anbindung-meter:300}") double maxAnbindungMeter) {
        this.restClient = builder.baseUrl(basisUrl).build();
        this.maxAnbindungMeter = maxAnbindungMeter;
    }

    @Override
    public Routendaten berechneWeg(Standort start, Standort ziel, Wegart wegart) {
        GhAntwort antwort;
        try {
            antwort = restClient.get()
                    .uri(uri -> uri.path("/route")
                            .queryParam("point", start.breite() + "," + start.laenge())
                            .queryParam("point", ziel.breite() + "," + ziel.laenge())
                            .queryParam("profile", wegart.graphHopperProfil())
                            .queryParam("points_encoded", false)
                            .queryParam("instructions", false)
                            .queryParam("locale", "de")
                            .build())
                    .retrieve()
                    .body(GhAntwort.class);
        } catch (HttpClientErrorException e) {
            // GraphHopper answers 400 if a point cannot be snapped or no connection exists
            LOG.info("GraphHopper hat keinen Weg gefunden: HTTP {}", e.getStatusCode().value());
            return Routendaten.nichtGefunden("Ziel nicht erreichbar / kein Weg gefunden");
        } catch (ResourceAccessException e) {
            throw new KartendienstNichtErreichbarException("Kartendienst nicht erreichbar", e);
        }

        if (antwort == null || antwort.paths() == null || antwort.paths().isEmpty()) {
            return Routendaten.nichtGefunden("Ziel nicht erreichbar / kein Weg gefunden");
        }
        GhPfad pfad = antwort.paths().getFirst();

        // A start far away from the road network (e.g. in a field or on the lake) is snapped to a distant
        // road by GraphHopper. Such a result is not a usable route and counts as "kein Weg gefunden".
        List<Standort> angebunden = alsStandorte(pfad.snappedWaypoints());
        if (!angebunden.isEmpty() && angebunden.getFirst().distanzBerechnen(start) > maxAnbindungMeter) {
            return Routendaten.nichtGefunden("Startstandort liegt nicht am Wegenetz (Entfernung "
                    + Math.round(angebunden.getFirst().distanzBerechnen(start)) + " m)");
        }

        return new Routendaten(true, alsStandorte(pfad.points()), pfad.distance(), pfad.time() / 60_000.0, null);
    }

    private static List<Standort> alsStandorte(GhGeometrie geometrie) {
        List<Standort> standorte = new ArrayList<>();
        if (geometrie == null || geometrie.coordinates() == null) {
            return standorte;
        }
        // GeoJSON order is [longitude, latitude]
        for (double[] koordinate : geometrie.coordinates()) {
            standorte.add(new Standort(koordinate[1], koordinate[0]));
        }
        return standorte;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GhAntwort(List<GhPfad> paths) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GhPfad(double distance, long time, GhGeometrie points, GhGeometrie snappedWaypoints) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GhGeometrie(List<double[]> coordinates) {
    }
}
