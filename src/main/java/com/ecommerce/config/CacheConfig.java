package com.ecommerce.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures Spring's caching layer for frequently read, infrequently updated data.
 *
 * <p>Cache strategy:
 * <ul>
 *   <li><b>products</b>  – individual product look-ups; evicted when a product
 *       is created, updated, or deleted.</li>
 *   <li><b>categories</b> – category tree; evicted on category mutations.
 *       The category tree changes very rarely, so cache TTL is not critical.</li>
 * </ul>
 *
 * <p>The backing store is a {@link ConcurrentMapCacheManager} (an in-process
 * {@code ConcurrentHashMap}). For production deployments with multiple nodes,
 * replace this with a distributed cache such as Redis:
 * <pre>
 *   implementation 'org.springframework.boot:spring-boot-starter-data-redis'
 * </pre>
 * and configure {@code spring.cache.type=redis} in {@code application.yml}.
 *
 * <p>Cache names referenced by {@code @Cacheable} / {@code @CacheEvict}
 * annotations must be registered here, otherwise Spring throws at runtime.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /**
     * The primary cache manager bean.
     *
     * <p>Lists every logical cache name used in the application so that
     * {@code @Cacheable("products")} annotations resolve at startup rather
     * than failing at first access.
     *
     * @return a {@link CacheManager} backed by in-process hash maps
     */
    @Bean
    public CacheManager cacheManager() {
        // Register cache names explicitly – Spring will create a ConcurrentHashMap for each
        return new ConcurrentMapCacheManager("products", "categories");
    }
}
