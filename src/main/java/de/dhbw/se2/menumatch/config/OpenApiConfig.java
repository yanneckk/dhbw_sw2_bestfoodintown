package de.dhbw.se2.menumatch.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Machine readable interface description for the parallel development of the Basis-App (A02).
 * Available at /v3/api-docs (JSON) and /swagger-ui.html.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI menuMatchOpenApi() {
        return new OpenAPI().info(new Info()
                .title("MenuMatch - BasisAppSchnittstelle (S01)")
                .version("v1")
                .description("Operationen suche_essensangebote (SF01) und ermittle_weg (SF02). "
                        + "Standortdaten werden ausschliesslich im Request-Body uebertragen."));
    }
}
