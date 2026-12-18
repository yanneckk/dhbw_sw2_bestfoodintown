package de.dhbw.se2.menumatch.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves the static Basis-App simulator under /basis-app/. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/basis-app", "/basis-app/");
        registry.addViewController("/basis-app/").setViewName("forward:/basis-app/index.html");
    }
}
