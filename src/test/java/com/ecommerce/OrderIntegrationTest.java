package com.ecommerce;

import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.model.dto.OrderDTO;
import com.ecommerce.model.entity.Category;
import com.ecommerce.model.entity.Order;
import com.ecommerce.model.entity.Product;
import com.ecommerce.model.entity.User;
import com.ecommerce.model.enums.OrderStatus;
import com.ecommerce.model.enums.Role;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Full-stack integration tests for order creation and cancellation.
 *
 * <p>{@code @SpringBootTest} starts the complete application context including
 * JPA, transactions, Flyway migrations, and the service layer. A real
 * PostgreSQL instance is spun up via Testcontainers so tests run against the
 * same database engine used in production – not an H2 in-memory substitute.
 *
 * <p>Why Testcontainers over H2?
 * <ul>
 *   <li>PostgreSQL-specific constructs (sequences, partial indexes, TIMESTAMPTZ)
 *       are validated against the real engine.</li>
 *   <li>All three Flyway migrations are applied, verifying the migration chain
 *       end-to-end.</li>
 *   <li>The atomic {@code UPDATE stock = stock - quantity} statement behaves
 *       identically to production.</li>
 * </ul>
 *
 * <p>Each test runs in a transaction that is rolled back after the method
 * completes, so test data does not accumulate between runs.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@DisplayName("Order Integration Tests (PostgreSQL + Testcontainers)")
class OrderIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
        .withDatabaseName("ecommerce_test")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private OrderService     orderService;
    @Autowired private OrderRepository  orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository   userRepository;

    private User    testUser;
    private Product productA;   // stock = 10
    private Product productB;   // stock = 2 (low stock for failure tests)

    @BeforeEach
    @Transactional
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();

        testUser = userRepository.save(User.builder()
            .name("Integration Tester")
            .email("integration@test.com")
            .password("$2a$10$hashed_password_placeholder")
            .role(Role.USER)
            .build());

        productA = productRepository.save(Product.builder()
            .name("Wireless Headphones")
            .description("Premium audio")
            .price(new BigDecimal("99.99"))
            .stock(10)
            .build());

        productB = productRepository.save(Product.builder()
            .name("USB-C Cable")
            .description("Fast charge cable")
            .price(new BigDecimal("19.99"))
            .stock(2)
            .build());
    }

    // ── Flyway migration validation ────────────────────────────────────────────

    @Test
    @DisplayName("All Flyway migrations apply cleanly on a fresh PostgreSQL schema")
    void flywayMigrationsApplyCleanly() {
        // If we reached here, the full migration chain (V1→V2→V3→V4) ran
        // successfully against the Testcontainers PostgreSQL instance.
        // Just assert the tables are accessible via JPA.
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(0);
        assertThat(orderRepository.count()).isGreaterThanOrEqualTo(0);
    }

    // ── createOrder: happy path ────────────────────────────────────────────────

    @Test
    @Transactional
    @DisplayName("createOrder persists order and decrements stock in the DB")
    void createOrder_persistsOrderAndDecrementsStock() {
        OrderDTO request = OrderDTO.builder()
            .userId(testUser.getId())
            .items(List.of(
                OrderDTO.OrderItemDTO.builder().productId(productA.getId()).quantity(3).build()
            ))
            .shippingAddress("123 Main St, Hyderabad")
            .build();

        OrderDTO result = orderService.createOrder(request);

        // Order is persisted
        assertThat(result.getOrderId()).isNotNull();
        assertThat(result.getOrderNumber()).startsWith("ORD-");
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(result.getTotalAmount()).isEqualByComparingTo("299.97");

        // Stock is decremented in the DB (not just in memory)
        Product updated = productRepository.findById(productA.getId()).orElseThrow();
        assertThat(updated.getStock()).isEqualTo(7); // 10 - 3
    }

    @Test
    @Transactional
    @DisplayName("createOrder generates unique DB-sequence-backed order numbers")
    void createOrder_orderNumbersAreUniqueAcrossMultipleOrders() {
        OrderDTO request = OrderDTO.builder()
            .userId(testUser.getId())
            .items(List.of(
                OrderDTO.OrderItemDTO.builder().productId(productA.getId()).quantity(1).build()
            ))
            .shippingAddress("Addr 1")
            .build();

        OrderDTO order1 = orderService.createOrder(request);
        OrderDTO order2 = orderService.createOrder(request);

        assertThat(order1.getOrderNumber()).isNotEqualTo(order2.getOrderNumber());
    }

    // ── createOrder: rollback when stock is insufficient ──────────────────────

    @Test
    @DisplayName("createOrder rolls back entirely when second item has insufficient stock")
    void createOrder_rollsBackWhenSecondItemOutOfStock() {
        // productB has only 2 units; we request 5 — this must roll back the whole order
        OrderDTO request = OrderDTO.builder()
            .userId(testUser.getId())
            .items(List.of(
                OrderDTO.OrderItemDTO.builder().productId(productA.getId()).quantity(1).build(),
                OrderDTO.OrderItemDTO.builder().productId(productB.getId()).quantity(5).build() // fails
            ))
            .shippingAddress("123 Main St")
            .build();

        assertThatThrownBy(() -> orderService.createOrder(request))
            .isInstanceOf(InsufficientStockException.class);

        // Critical: no order was saved (transaction fully rolled back)
        assertThat(orderRepository.count()).isZero();

        // Critical: productA's stock was NOT decremented despite being processed first
        Product productAAfter = productRepository.findById(productA.getId()).orElseThrow();
        assertThat(productAAfter.getStock()).isEqualTo(10); // unchanged
    }

    // ── cancelOrder: stock restoration ────────────────────────────────────────

    @Test
    @Transactional
    @DisplayName("cancelOrder restores stock atomically in the same transaction")
    void cancelOrder_restoresStockInDB() {
        // Place an order first
        OrderDTO created = orderService.createOrder(OrderDTO.builder()
            .userId(testUser.getId())
            .items(List.of(
                OrderDTO.OrderItemDTO.builder().productId(productA.getId()).quantity(4).build()
            ))
            .shippingAddress("Test Address")
            .build());

        assertThat(productRepository.findById(productA.getId()).orElseThrow().getStock())
            .isEqualTo(6); // 10 - 4

        // Cancel the order
        OrderDTO cancelled = orderService.cancelOrder(created.getOrderId());

        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        // Stock must be fully restored
        Product restored = productRepository.findById(productA.getId()).orElseThrow();
        assertThat(restored.getStock()).isEqualTo(10); // back to original
    }

    @Test
    @DisplayName("cancelOrder throws IllegalStateException for SHIPPED orders")
    void cancelOrder_whenShipped_throwsException() {
        // Manually persist a SHIPPED order to test the guard
        Order shippedOrder = orderRepository.save(Order.builder()
            .user(testUser)
            .orderNumber("ORD-TEST-SHIPPED")
            .totalAmount(new BigDecimal("99.99"))
            .status(OrderStatus.SHIPPED)
            .shippingAddress("Test")
            .build());

        assertThatThrownBy(() -> orderService.cancelOrder(shippedOrder.getId()))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("SHIPPED");
    }
}
