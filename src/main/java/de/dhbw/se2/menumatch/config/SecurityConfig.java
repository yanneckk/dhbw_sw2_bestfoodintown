package de.dhbw.se2.menumatch.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration (decision E05).
 * <ul>
 *   <li>S01 REST interface for the Basis-App: stateless, no session, no CSRF token</li>
 *   <li>S02 data maintenance: form login for Gastronomen, CSRF protection, BCrypt password hashes</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/basis-app/**", "/", "/index.html", "/css/**", "/error").permitAll()
                        .requestMatchers("/datenpflege/anmeldung").permitAll()
                        .requestMatchers("/datenpflege/**").hasRole("GASTRONOM")
                        .anyRequest().denyAll())
                // The REST API is called by the Basis-App without browser session
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .formLogin(form -> form
                        .loginPage("/datenpflege/anmeldung")
                        .loginProcessingUrl("/datenpflege/anmeldung")
                        .usernameParameter("email")
                        .passwordParameter("passwort")
                        .defaultSuccessUrl("/datenpflege", true)
                        .failureUrl("/datenpflege/anmeldung?fehler")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/datenpflege/abmelden")
                        .logoutSuccessUrl("/datenpflege/anmeldung?abgemeldet"));
        return http.build();
    }

    /** Gastronomen are identified by their unique email address (dialog "Anmeldung"). */
    @Bean
    UserDetailsService gastronomDetailsService(JdbcTemplate jdbc) {
        return email -> jdbc.query(
                        "SELECT email, passwort_hash FROM gastronom WHERE lower(email) = lower(?)",
                        (rs, i) -> User.withUsername(rs.getString("email"))
                                .password(rs.getString("passwort_hash"))
                                .roles("GASTRONOM")
                                .build(),
                        email)
                .stream()
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Unbekannter Gastronom"));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
