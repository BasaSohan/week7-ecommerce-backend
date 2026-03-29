package com.ecommerce;

import com.ecommerce.model.entity.Product;
import com.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for {@link ProductRepository}.
 *
 * <p>{@code @DataJpaTest} spins up a minimal Spring context containing only
 * JPA components (entities, repositories, and an in-memory H2 database).
 * Flyway migrations are disabled in this slice; Hibernate creates the schema
 * from the entity mappings automatically.
 *
 * <p>Each test method runs in a transaction that is rolled back after the
 * method completes, so tests do not pollute each other's data.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ProductRepository Integration Tests")
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;  // helper for persisting test data

    @Autowired
    private ProductRepository productRepository;

    private Product headphones;
    private Product cable;
    private Product shirt;

    @BeforeEach
    void setUp() {
        // Persist three products; entityManager.persistAndFlush writes immediately
        // so queries in the same transaction see the data.
        headphones = entityManager.persistAndFlush(Product.builder()
            .name("Wireless Headphones")
            .description("Premium noise-cancelling audio")
            .price(new BigDecimal("299.99"))
            .stock(20)
            .build());

        cable = entityManager.persistAndFlush(Product.builder()
            .name("USB-C Cable")
            .description("Fast charging cable")
            .price(new BigDecimal("19.99"))
            .stock(5)  // low stock for threshold tests
            .build());

        shirt = entityManager.persistAndFlush(Product.builder()
            .name("Cotton Oxford Shirt")
            .description("Classic formal shirt")
            .price(new BigDecimal("59.99"))
            .stock(75)
            .build());
    }

    // ── searchByKeyword ────────────────────────────────────────────────────────

    @Test
    @DisplayName("searchByKeyword finds products matching name case-insensitively")
    void searchByKeyword_matchesNameCaseInsensitive() {
        Page<Product> result = productRepository.searchByKeyword("headphone", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Wireless Headphones");
    }

    @Test
    @DisplayName("searchByKeyword finds products matching description")
    void searchByKeyword_matchesDescription() {
        Page<Product> result = productRepository.searchByKeyword("charging", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("USB-C Cable");
    }

    @Test
    @DisplayName("searchByKeyword returns empty page when no match found")
    void searchByKeyword_noMatch_returnsEmptyPage() {
        Page<Product> result = productRepository.searchByKeyword("nonexistent", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isZero();
    }

    // ── findByPriceBetween ─────────────────────────────────────────────────────

    @Test
    @DisplayName("findByPriceBetween returns products in the given price range")
    void findByPriceBetween_returnsProductsInRange() {
        Page<Product> result = productRepository.findByPriceBetween(
            new BigDecimal("10.00"), new BigDecimal("100.00"), PageRequest.of(0, 10));

        // cable (19.99) and shirt (59.99) are within range; headphones (299.99) are not
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent())
            .extracting(Product::getName)
            .containsExactlyInAnyOrder("USB-C Cable", "Cotton Oxford Shirt");
    }

    // ── findLowStockProducts ───────────────────────────────────────────────────

    @Test
    @DisplayName("findLowStockProducts returns items below the given threshold")
    void findLowStockProducts_returnsItemsBelowThreshold() {
        List<Product> lowStock = productRepository.findLowStockProducts(10);

        // Only cable has stock = 5, which is below threshold 10
        assertThat(lowStock).hasSize(1);
        assertThat(lowStock.get(0).getName()).isEqualTo("USB-C Cable");
    }

    @Test
    @DisplayName("findLowStockProducts returns empty list when all items have sufficient stock")
    void findLowStockProducts_allSufficient_returnsEmpty() {
        List<Product> lowStock = productRepository.findLowStockProducts(3);  // threshold below all stocks

        assertThat(lowStock).isEmpty();
    }

    // ── decrementStock ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("decrementStock reduces the stock count by the specified quantity")
    void decrementStock_reducesStockCorrectly() {
        // Act: decrement cable stock from 5 to 3
        productRepository.decrementStock(cable.getId(), 2);
        entityManager.flush();
        entityManager.clear();  // clear the 1st-level cache so findById hits the DB

        // Assert
        Product updated = productRepository.findById(cable.getId()).orElseThrow();
        assertThat(updated.getStock()).isEqualTo(3);
    }
}
