package io.github.jacobbulicek.toucanbot.backend.config;

import io.github.jacobbulicek.toucanbot.backend.security.ApiKeyAuthFilter;
import io.github.jacobbulicek.toucanbot.backend.security.RateLimitFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class ApiSecurityConfig {

    private final String apiKey;

    public ApiSecurityConfig(@Value("${TOUCAN_API_KEY:}") String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "TOUCAN_API_KEY is not set. The backend refuses to start without an API key "
                            + "rather than run with authentication effectively disabled. Set the "
                            + "TOUCAN_API_KEY environment variable to a long random value, for "
                            + "example one generated with: openssl rand -hex 32");
        }
        this.apiKey = apiKey;
    }

    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration(CorsConfigurationSource corsConfigurationSource) {
        FilterRegistrationBean<CorsFilter> registration =
                new FilterRegistrationBean<>(new CorsFilter(corsConfigurationSource));
        registration.addUrlPatterns("/*");
        // CORS filter runs before the auth filter so rejected 401 responses still carry CORS headers; without that the browser blocks the dashboard from seeing the 401.
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<ApiKeyAuthFilter> apiKeyAuthFilterRegistration() {
        FilterRegistrationBean<ApiKeyAuthFilter> registration =
                new FilterRegistrationBean<>(new ApiKeyAuthFilter(apiKey));
        registration.addUrlPatterns("/api/*", "/actuator/info");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration() {
        FilterRegistrationBean<RateLimitFilter> registration =
                new FilterRegistrationBean<>(new RateLimitFilter());
        registration.addUrlPatterns("/api/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }
}
