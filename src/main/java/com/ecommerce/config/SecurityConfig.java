package com.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP Security configuration.
 *
 * <p>Current rules:
 * <ul>
 *   <li>Public: {@code GET /api/products/**}, registration, login, and actuator health.</li>
 *   <li>Admin-only: {@code POST/PUT/DELETE /api/products/**}.</li>
 *   <li>Authenticated: all other endpoints.</li>
 * </ul>
 *
 * <p><strong>Production note</strong>: CSRF is disabled here to simplify
 * stateless REST API development. If you add session-based authentication,
 * re-enable CSRF protection. For JWT-based auth, a filter that validates the
 * token should be inserted before {@code UsernamePasswordAuthenticationFilter}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Defines the security filter chain applied to every incoming HTTP request.
     *
     * @param http the {@link HttpSecurity} DSL provided by Spring Security
     * @return the built {@link SecurityFilterChain}
     * @throws Exception if configuration fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for stateless REST APIs (safe without session cookies)
            .csrf(AbstractHttpConfigurer::disable)

            .authorizeHttpRequests(auth -> auth
                // Public read-only access to the product catalogue
                .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                // Auth endpoints must be open for registration and login
                .requestMatchers("/api/auth/**").permitAll()
                // Actuator health and info are open for load-balancer probes
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                // Product mutations are restricted to administrators
                .requestMatchers(HttpMethod.POST,   "/api/products/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/api/products/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/products/**").hasRole("ADMIN")
                // All other endpoints require authentication
                .anyRequest().authenticated()
            )
            // Use HTTP Basic for simplicity; replace with JWT filter for production
            .httpBasic(basic -> {});

        return http.build();
    }

    /**
     * BCrypt password encoder with default strength (10 rounds).
     *
     * <p>BCrypt is a deliberately slow hashing function designed to resist
     * brute-force attacks. The cost factor can be increased (up to 31) as
     * hardware improves. Never use MD5 or SHA-1 for password storage.
     *
     * @return a {@link PasswordEncoder} bean available throughout the context
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
