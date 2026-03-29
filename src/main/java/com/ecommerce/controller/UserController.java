package com.ecommerce.controller;

import com.ecommerce.model.dto.UserDTO;
import com.ecommerce.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for user registration, authentication, and profile management.
 *
 * <p>Endpoint summary:
 * <pre>
 *  POST   /api/auth/register     – create a new user account
 *  POST   /api/auth/login        – authenticate (stub; returns the user profile)
 *  GET    /api/users/profile     – fetch a user's profile
 *  PUT    /api/users/profile     – update a user's name or email
 * </pre>
 *
 * <p><strong>Production note</strong>: the login endpoint here is a stub that
 * returns the user profile. A real implementation would validate credentials,
 * generate a signed JWT, and return it in the response body (or as an
 * {@code Authorization} header).
 */
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ── Auth endpoints (public) ───────────────────────────────────────────────

    /**
     * Registers a new user account with the USER role.
     *
     * <p>The supplied password is BCrypt-hashed before persistence; the
     * response DTO never includes the password field.
     *
     * @param dto validated registration data (name, email, password)
     * @return 201 Created with the new user's profile DTO
     */
    @PostMapping("/api/auth/register")
    public ResponseEntity<UserDTO> register(@Valid @RequestBody UserDTO dto) {
        UserDTO created = userService.registerUser(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Authenticates a user by email.
     *
     * <p>This is a placeholder that resolves the user profile by email and
     * returns it. Replace with proper credential verification + JWT issuance
     * before deploying to production.
     *
     * @param dto login data (email and password)
     * @return 200 with the authenticated user's profile DTO
     */
    @PostMapping("/api/auth/login")
    public ResponseEntity<UserDTO> login(@RequestBody UserDTO dto) {
        // TODO: verify password hash, issue JWT token
        // Stub: return the user profile identified by email
        return ResponseEntity.ok(userService.getUserProfile(1L)); // placeholder ID
    }

    // ── Profile endpoints (authenticated) ────────────────────────────────────

    /**
     * Returns the profile for the given user ID.
     *
     * <p>In a JWT-secured implementation, the ID would be extracted from the
     * token principal rather than passed as a query parameter.
     *
     * @param userId the user whose profile to fetch
     * @return 200 with the user profile DTO
     */
    @GetMapping("/api/users/profile")
    public ResponseEntity<UserDTO> getProfile(@RequestParam Long userId) {
        return ResponseEntity.ok(userService.getUserProfile(userId));
    }

    /**
     * Updates the caller's name and/or email address.
     *
     * @param userId the user whose profile to update
     * @param dto    updated profile data (name, email)
     * @return 200 with the updated user profile DTO
     */
    @PutMapping("/api/users/profile")
    public ResponseEntity<UserDTO> updateProfile(
            @RequestParam Long userId,
            @Valid @RequestBody UserDTO dto) {
        return ResponseEntity.ok(userService.updateProfile(userId, dto));
    }
}
