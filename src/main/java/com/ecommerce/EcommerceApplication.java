package com.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the E-Commerce Backend application.
 *
 * <p>{@code @SpringBootApplication} is a meta-annotation that combines:
 * <ul>
 *   <li>{@code @SpringBootConfiguration} – marks this as a configuration class.</li>
 *   <li>{@code @EnableAutoConfiguration} – lets Spring Boot auto-configure beans
 *       based on dependencies on the classpath (e.g. DataSource, JPA, Security).</li>
 *   <li>{@code @ComponentScan} – scans {@code com.ecommerce} and all sub-packages
 *       for {@code @Component}, {@code @Service}, {@code @Repository},
 *       {@code @Controller}, and {@code @Configuration} classes.</li>
 * </ul>
 *
 * <p>JPA Auditing (for {@code @CreatedDate} / {@code @LastModifiedDate}) is
 * activated by {@link com.ecommerce.config.DatabaseConfig}.
 *
 * <p><strong>How to run:</strong>
 * <pre>
 *   # With Docker (recommended for first run):
 *   docker-compose up -d
 *
 *   # Manually (PostgreSQL must be running on localhost:5432):
 *   mvn clean package -DskipTests
 *   java -jar target/ecommerce-backend-1.0.0.jar
 * </pre>
 */
@SpringBootApplication
public class EcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}
