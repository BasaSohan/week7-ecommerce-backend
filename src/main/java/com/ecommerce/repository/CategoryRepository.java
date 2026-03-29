package com.ecommerce.repository;

import com.ecommerce.model.entity.Category;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data-access layer for {@link Category} entities.
 *
 * <p>The category tree is small and changes very rarely, making it an ideal
 * candidate for caching. Results of {@link #findAllTopLevel} are cached so
 * that navigation menus and product filters can be served without a database
 * round-trip on every request.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Returns all top-level categories (those with no parent).
     *
     * <p>Results are cached under the key {@code "allTopLevel"}. The cache
     * must be evicted whenever a category is created, updated, or deleted.
     *
     * @return list of root categories (never null, may be empty)
     */
    @Cacheable(value = "categories", key = "'allTopLevel'")
    @Query("SELECT c FROM Category c WHERE c.parentCategory IS NULL")
    List<Category> findAllTopLevel();
}
