package com.ecommerce;

import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.dto.ProductDTO;
import com.ecommerce.model.entity.Category;
import com.ecommerce.model.entity.Product;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ProductService}.
 *
 * <p>Uses Mockito to isolate the service from the repository layer so that
 * each test only verifies business logic. No database is started.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock private ProductRepository  productRepository;
    @Mock private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = Product.builder()
            .id(1L)
            .name("Wireless Headphones")
            .description("Premium audio device")
            .price(new BigDecimal("299.99"))
            .stock(50)
            .build();
    }

    // ── getProductById ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("getProductById returns DTO when product exists")
    void getProductById_whenFound_returnsDTO() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));

        ProductDTO result = productService.getProductById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Wireless Headphones");
        assertThat(result.getPrice()).isEqualByComparingTo("299.99");
        assertThat(result.getStock()).isEqualTo(50);
    }

    @Test
    @DisplayName("getProductById throws ResourceNotFoundException when product is missing")
    void getProductById_whenNotFound_throwsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("99");
    }

    // ── getAllProducts ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("getAllProducts returns paginated DTO page")
    void getAllProducts_returnsMappedPage() {
        Page<Product> productPage = new PageImpl<>(List.of(testProduct));
        when(productRepository.findAll(any(PageRequest.class))).thenReturn(productPage);

        Page<ProductDTO> result = productService.getAllProducts(PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Wireless Headphones");
    }

    // ── createProduct ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("createProduct persists and returns the saved product")
    void createProduct_savesAndReturnsDTO() {
        ProductDTO dto = ProductDTO.builder()
            .name("New Product").price(new BigDecimal("49.99")).stock(100).build();

        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        ProductDTO result = productService.createProduct(dto);

        assertThat(result).isNotNull();
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("createProduct validates category exists before saving")
    void createProduct_withValidCategory_loadsCategory() {
        Category cat = Category.builder().id(5L).name("Electronics").build();
        ProductDTO dto = ProductDTO.builder()
            .name("Product").price(new BigDecimal("99.99")).stock(10).categoryId(5L).build();

        when(categoryRepository.findById(5L)).thenReturn(Optional.of(cat));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        productService.createProduct(dto);

        verify(categoryRepository, times(1)).findById(5L);
    }

    @Test
    @DisplayName("createProduct throws ResourceNotFoundException when category does not exist")
    void createProduct_withInvalidCategory_throwsException() {
        ProductDTO dto = ProductDTO.builder()
            .name("Product").price(new BigDecimal("99.99")).stock(10).categoryId(999L).build();

        when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.createProduct(dto))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Category")
            .hasMessageContaining("999");
    }

    // ── updateProduct ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateProduct applies new values and saves")
    void updateProduct_updatesFieldsAndSaves() {
        ProductDTO dto = ProductDTO.builder()
            .name("Updated Name").price(new BigDecimal("199.99")).stock(30).build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        productService.updateProduct(1L, dto);

        verify(productRepository).save(argThat(p ->
            p.getName().equals("Updated Name") &&
            p.getPrice().compareTo(new BigDecimal("199.99")) == 0 &&
            p.getStock() == 30
        ));
    }

    @Test
    @DisplayName("updateProduct throws ResourceNotFoundException for unknown product")
    void updateProduct_whenNotFound_throwsException() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(42L, ProductDTO.builder().build()))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("42");
    }

    // ── deleteProduct ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("deleteProduct calls repository deleteById")
    void deleteProduct_whenExists_callsRepository() {
        when(productRepository.existsById(1L)).thenReturn(true);

        productService.deleteProduct(1L);

        verify(productRepository, times(1)).deleteById(1L);
    }

    @Test
    @DisplayName("deleteProduct throws ResourceNotFoundException when product is missing")
    void deleteProduct_whenNotFound_throwsException() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProduct(99L))
            .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).deleteById(anyLong());
    }

    // ── getLowStockProducts ────────────────────────────────────────────────────

    @Test
    @DisplayName("getLowStockProducts returns products below threshold")
    void getLowStockProducts_returnsMatchingProducts() {
        when(productRepository.findLowStockProducts(10)).thenReturn(List.of(testProduct));

        List<ProductDTO> result = productService.getLowStockProducts(10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Wireless Headphones");
    }

    @Test
    @DisplayName("getLowStockProducts returns empty list when all products have sufficient stock")
    void getLowStockProducts_whenNoneBelow_returnsEmpty() {
        when(productRepository.findLowStockProducts(5)).thenReturn(List.of());

        List<ProductDTO> result = productService.getLowStockProducts(5);

        assertThat(result).isEmpty();
    }
}
