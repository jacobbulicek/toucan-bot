package io.github.jacobbulicek.toucanbot.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class WebConfig {

    private static final String DEV_FRONTEND_ORIGIN = "http://localhost:5173";

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration apiCors = new CorsConfiguration();
        apiCors.setAllowedOrigins(List.of(DEV_FRONTEND_ORIGIN));
        apiCors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        apiCors.setAllowedHeaders(List.of("*"));
        apiCors.setAllowCredentials(false);

        CorsConfiguration actuatorCors = new CorsConfiguration();
        actuatorCors.setAllowedOrigins(List.of(DEV_FRONTEND_ORIGIN));
        actuatorCors.setAllowedMethods(List.of("GET", "OPTIONS"));
        actuatorCors.setAllowedHeaders(List.of("*"));
        actuatorCors.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", apiCors);
        source.registerCorsConfiguration("/actuator/**", actuatorCors);
        return source;
    }
}
