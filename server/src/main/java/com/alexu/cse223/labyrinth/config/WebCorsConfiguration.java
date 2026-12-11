package com.alexu.cse223.labyrinth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS rules for the REST API, so a browser page served from the Angular dev server may call {@code /api/**}.
 *
 * <p>With {@code npm start} the Angular proxy forwards {@code /api} to port 8080, but it keeps the browser's
 * {@code Origin} header. Spring therefore still treats the call as cross-origin: every address the client can be
 * opened from must be listed in {@code labyrinth.cors.allowed-origins}, otherwise POST and DELETE calls get
 * "403 Invalid CORS request".</p>
 */
@Configuration(proxyBeanMethods = false)
public class WebCorsConfiguration implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    /**
     * Creates the configuration.
     *
     * @param allowedOrigins comma-separated origins from {@code labyrinth.cors.allowed-origins}
     */
    public WebCorsConfiguration(
            @Value("${labyrinth.cors.allowed-origins:http://localhost:4200,http://127.0.0.1:4200}")
            String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins.clone();
    }

    /**
     * Applies configured browser origins and the methods and headers needed by the Angular client.
     * @param registry Spring MVC registry receiving the API CORS mapping
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Location")
                .maxAge(3600);
    }
}
