package com.ecommerce;

import com.ecommerce.controller.ProductController;
import com.ecommerce.exception.GlobalExceptionHandler;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.dto.ProductDTO;
import com.ecommerce.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web layer (MockMvc) tests for {@link ProductController}.
 *
 * <p>{@code @WebMvcTest} loads only the Spring MVC components (controllers,
 * filters, converters) without starting the full application context.
 * Service beans are mocked with {@code @MockBean}.
 *
 * <p>{@code @WithMockUser} provides an authenticated principal so that
 * Spring Security does not reject requests with 401/403.
 */
@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("ProductController Web Layer Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    // ── GET /api/products ──────────────────────────────────────────────────────

    @Test
    @WithMockUser
    @DisplayName("GET /api/products returns 200 with paginated products")
    void getAll_returns200WithProducts() throws Exception {
        ProductDTO dto = ProductDTO.builder()
            .id(1L).name("Headphones").price(new BigDecimal("99.99")).stock(10).build();
        Page<ProductDTO> page = new PageImpl<>(List.of(dto));

        when(productService.getAllProducts(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].name").value("Headphones"))
            .andExpect(jsonPath("$.content[0].price").value(99.99));
    }

    // ── GET /api/products/{id} ─────────────────────────────────────────────────

    @Test
    @WithMockUser
    @DisplayName("GET /api/products/{id} returns 200 when product exists")
    void getById_whenFound_returns200() throws Exception {
        ProductDTO dto = ProductDTO.builder()
            .id(1L).name("Headphones").price(new BigDecimal("99.99")).stock(10).build();

        when(productService.getProductById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/products/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Headphones"));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/products/{id} returns 404 when product does not exist")
    void getById_whenNotFound_returns404() throws Exception {
        when(productService.getProductById(99L))
            .thenThrow(new ResourceNotFoundException("Product", 99L));

        mockMvc.perform(get("/api/products/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("99")));
    }

    // ── POST /api/products ─────────────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/products returns 201 when request body is valid")
    void create_withValidBody_returns201() throws Exception {
        ProductDTO requestDTO = ProductDTO.builder()
            .name("New Product").price(new BigDecimal("49.99")).stock(100).build();
        ProductDTO responseDTO = ProductDTO.builder()
            .id(2L).name("New Product").price(new BigDecimal("49.99")).stock(100).build();

        when(productService.createProduct(any(ProductDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(requestDTO)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.name").value("New Product"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/products returns 400 when name is blank")
    void create_withBlankName_returns400() throws Exception {
        // Missing name field violates @NotBlank constraint
        ProductDTO invalidDTO = ProductDTO.builder()
            .name("").price(new BigDecimal("49.99")).stock(10).build();

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidDTO)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    // ── DELETE /api/products/{id} ──────────────────────────────────────────────

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE /api/products/{id} returns 204 on success")
    void delete_whenFound_returns204() throws Exception {
        doNothing().when(productService).deleteProduct(1L);

        mockMvc.perform(delete("/api/products/1"))
            .andExpect(status().isNoContent());

        verify(productService, times(1)).deleteProduct(1L);
    }
}
