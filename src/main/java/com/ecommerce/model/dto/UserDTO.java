package com.ecommerce.model.dto;

import jakarta.validation.constraints.*;
import lombok.*;

/**
 * DTO for user registration, login, and profile operations.
 *
 * <p>The {@code password} field is present on <em>write</em> operations
 * (register, change-password) and <strong>never</strong> included in responses.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {

    private Long id;

    @NotBlank(message = "Name is required")
    @Size(max = 100)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String email;

    /**
     * Raw password supplied by the caller.
     * This field is hashed before storage and excluded from API responses.
     */
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    private String role;
}
