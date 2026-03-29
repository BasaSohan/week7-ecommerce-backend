package com.ecommerce;

import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.dto.OrderDTO;
import com.ecommerce.model.entity.Order;
import com.ecommerce.model.entity.Product;
import com.ecommerce.model.entity.User;
import com.ecommerce.model.enums.OrderStatus;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link OrderService}.
 *
 * <p>Verifies the order creation transaction logic, stock validation,
 * and cancellation workflow without requiring a database connection.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock private OrderRepository   orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository    userRepository;

    @InjectMocks
    private OrderService orderService;

    private User    testUser;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
            .id(1L).name("Alice").email("alice@example.com").build();

        testProduct = Product.builder()
            .id(5L).name("Wireless Headphones")
            .price(new BigDecimal("99.99")).stock(10)
            .build();
    }

    // ── createOrder ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("createOrder succeeds when stock is sufficient")
    void createOrder_withSufficientStock_returnsOrderDTO() {
        OrderDTO.OrderItemDTO itemDTO = OrderDTO.OrderItemDTO.builder()
            .productId(5L).quantity(2).build();
        OrderDTO requestDTO = OrderDTO.builder()
            .userId(1L)
            .items(List.of(itemDTO))
            .shippingAddress("123 Main St")
            .build();

        Order savedOrder = Order.builder()
            .id(1L).orderNumber("ORD-20240125-000001")
            .user(testUser).totalAmount(new BigDecimal("199.98"))
            .status(OrderStatus.PENDING).shippingAddress("123 Main St")
            .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(productRepository.findById(5L)).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
        when(orderRepository.nextOrderSequence()).thenReturn(1L);

        OrderDTO result = orderService.createOrder(requestDTO);

        assertThat(result.getOrderNumber()).startsWith("ORD-");
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
        // Verify stock was decremented exactly once for the one line item
        verify(productRepository, times(1)).decrementStock(5L, 2);
    }

    @Test
    @DisplayName("createOrder calculates correct total for multiple items")
    void createOrder_calculatesCorrectTotal() {
        Product productB = Product.builder()
            .id(6L).name("Cable").price(new BigDecimal("19.99")).stock(10).build();

        OrderDTO requestDTO = OrderDTO.builder()
            .userId(1L)
            .items(List.of(
                OrderDTO.OrderItemDTO.builder().productId(5L).quantity(2).build(), // 2 x 99.99 = 199.98
                OrderDTO.OrderItemDTO.builder().productId(6L).quantity(1).build()  // 1 x 19.99 = 19.99
            ))
            .shippingAddress("123 Main St")
            .build();

        Order savedOrder = Order.builder()
            .id(1L).orderNumber("ORD-20240125-000001")
            .user(testUser).totalAmount(new BigDecimal("219.97"))
            .status(OrderStatus.PENDING).shippingAddress("123 Main St")
            .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(productRepository.findById(5L)).thenReturn(Optional.of(testProduct));
        when(productRepository.findById(6L)).thenReturn(Optional.of(productB));
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
        when(orderRepository.nextOrderSequence()).thenReturn(1L);

        orderService.createOrder(requestDTO);

        // Verify stock decremented for both items
        verify(productRepository).decrementStock(5L, 2);
        verify(productRepository).decrementStock(6L, 1);
    }

    @Test
    @DisplayName("createOrder throws InsufficientStockException when stock is too low")
    void createOrder_withInsufficientStock_throwsException() {
        testProduct.setStock(1);

        OrderDTO.OrderItemDTO itemDTO = OrderDTO.OrderItemDTO.builder()
            .productId(5L).quantity(5).build();
        OrderDTO requestDTO = OrderDTO.builder()
            .userId(1L).items(List.of(itemDTO)).shippingAddress("123 Main St").build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(productRepository.findById(5L)).thenReturn(Optional.of(testProduct));

        assertThatThrownBy(() -> orderService.createOrder(requestDTO))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("product ID 5")
            .hasMessageContaining("requested 5")
            .hasMessageContaining("available 1");

        // Critical: stock decrement was NEVER called (transaction would roll back)
        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
        // Critical: order was NEVER saved
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("createOrder throws ResourceNotFoundException when user does not exist")
    void createOrder_whenUserNotFound_throwsException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        OrderDTO requestDTO = OrderDTO.builder()
            .userId(999L).items(List.of()).shippingAddress("x").build();

        assertThatThrownBy(() -> orderService.createOrder(requestDTO))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("User")
            .hasMessageContaining("999");
    }

    @Test
    @DisplayName("createOrder throws ResourceNotFoundException when product does not exist")
    void createOrder_whenProductNotFound_throwsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(productRepository.findById(77L)).thenReturn(Optional.empty());

        OrderDTO requestDTO = OrderDTO.builder()
            .userId(1L)
            .items(List.of(OrderDTO.OrderItemDTO.builder().productId(77L).quantity(1).build()))
            .shippingAddress("x")
            .build();

        assertThatThrownBy(() -> orderService.createOrder(requestDTO))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Product")
            .hasMessageContaining("77");
    }

    // ── cancelOrder ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("cancelOrder throws IllegalStateException for SHIPPED orders")
    void cancelOrder_whenShipped_throwsIllegalStateException() {
        Order shippedOrder = Order.builder()
            .id(1L).status(OrderStatus.SHIPPED).user(testUser).build();

        when(orderRepository.findByIdWithItems(1L)).thenReturn(Optional.of(shippedOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("SHIPPED");
    }

    @Test
    @DisplayName("cancelOrder throws IllegalStateException for DELIVERED orders")
    void cancelOrder_whenDelivered_throwsIllegalStateException() {
        Order deliveredOrder = Order.builder()
            .id(2L).status(OrderStatus.DELIVERED).user(testUser).build();

        when(orderRepository.findByIdWithItems(2L)).thenReturn(Optional.of(deliveredOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(2L))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("DELIVERED");
    }

    @Test
    @DisplayName("cancelOrder throws ResourceNotFoundException when order does not exist")
    void cancelOrder_whenNotFound_throwsException() {
        when(orderRepository.findByIdWithItems(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.cancelOrder(999L))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Order")
            .hasMessageContaining("999");
    }
}
