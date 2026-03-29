package com.ecommerce.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Central JPA and database configuration.
 *
 * <p>Responsibilities of this class:
 * <ul>
 *   <li>{@code @EnableJpaAuditing} – activates {@code @CreatedDate} and
 *       {@code @LastModifiedDate} population on all entities that have
 *       {@code @EntityListeners(AuditingEntityListener.class)}.</li>
 *   <li>{@code @EnableJpaRepositories} – explicitly sets the package to scan
 *       for {@code JpaRepository} interfaces (optional but explicit is better).</li>
 *   <li>{@code @EnableTransactionManagement} – enables Spring's annotation-driven
 *       transaction management so that {@code @Transactional} methods work.</li>
 * </ul>
 *
 * <p>HikariCP (the default connection pool in Spring Boot 3) is configured via
 * {@code application.yml} under {@code spring.datasource.hikari}. No Java code
 * is needed for the pool itself.
 */
@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = "com.ecommerce.repository")
@EnableTransactionManagement
public class DatabaseConfig {
    /*
     * This class is intentionally empty. All its work is done by the three
     * annotations above. Keeping it as a named configuration class (rather than
     * putting the annotations on EcommerceApplication) keeps concerns separated
     * and makes it easier to test database configuration in isolation.
     */
}
