package com.smartassurance.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String GESTIONNAIRE = "GESTIONNAIRE";

    private final List<String> allowedOrigins;

    public SecurityConfig(@Value("${app.cors.allowed-origins:http://localhost:5173}") List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Jetons CSRF désactivés : le cookie de session est SameSite=Strict (application.properties), donc
                // absent des requêtes émises par un autre site, et CORS n'autorise que les origines du frontend.
                // À réactiver si le cookie devait passer en SameSite=None.
                .csrf(csrf -> csrf.disable()) // NOSONAR java:S4502, justifié ci-dessus
                .authorizeHttpRequests(auth -> auth
                        // /error : sinon un 400 sur un endpoint public serait transformé en 401
                        .requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/logout", "/error").permitAll()
                        .requestMatchers("/api/auth/utilisateurs/**").hasRole(ADMIN)
                        .requestMatchers("/api/clients/**", "/api/factures/**").hasAnyRole(ADMIN, GESTIONNAIRE)
                        .requestMatchers(HttpMethod.GET, "/api/demandes").hasAnyRole(ADMIN, GESTIONNAIRE)
                        .requestMatchers(HttpMethod.PUT, "/api/demandes/**").hasAnyRole(ADMIN, GESTIONNAIRE)
                        .anyRequest().authenticated()
                )
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
