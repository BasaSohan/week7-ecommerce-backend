package com.ecommerce.service;

import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.dto.UserDTO;
import com.ecommerce.model.entity.User;
import com.ecommerce.model.enums.Role;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for user registration and profile management.
 *
 * <p>Passwords are hashed with BCrypt via the {@link PasswordEncoder} bean
 * defined in {@link com.ecommerce.config.SecurityConfig}. Plain-text
 * passwords must <strong>never</strong> be stored or logged.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Registers a new user account.
     *
     * <p>Validates that the email is not already taken, then hashes the
     * password before persisting. The new user is assigned the {@code USER}
     * role by default.
     *
     * @param dto registration data (name, email, raw password)
     * @return the persisted user as a DTO (password field excluded)
     * @throws IllegalArgumentException if the email is already registered
     */
    @Transactional
    public UserDTO registerUser(UserDTO dto) {
        log.info("Registering new user with email: {}", dto.getEmail());

        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException(
                "Email address is already registered: " + dto.getEmail()
            );
        }

        User user = User.builder()
            .name(dto.getName())
            .email(dto.getEmail().toLowerCase())  // normalise to lower-case
            // Hash the password – never store plain text
            .password(passwordEncoder.encode(dto.getPassword()))
            .role(Role.USER)
            .build();

        User saved = userRepository.save(user);
        log.info("User registered with ID: {}", saved.getId());
        return toDTO(saved);
    }

    /**
     * Retrieves a user's public profile by their ID.
     *
     * @param userId the user's primary key
     * @return the user profile DTO (no password)
     * @throws ResourceNotFoundException if no user with the given ID exists
     */
    @Transactional(readOnly = true)
    public UserDTO getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return toDTO(user);
    }

    /**
     * Updates the mutable fields of a user's profile (name and email).
     *
     * <p>Password changes should go through a dedicated change-password
     * flow with current-password verification; they are intentionally
     * excluded here.
     *
     * @param userId the user whose profile to update
     * @param dto    the updated values
     * @return the updated user DTO
     * @throws ResourceNotFoundException if the user does not exist
     */
    @Transactional
    public UserDTO updateProfile(Long userId, UserDTO dto) {
        log.info("Updating profile for user ID: {}", userId);

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        user.setName(dto.getName());
        // Allow email update only if the new email is not taken by another user
        if (!user.getEmail().equals(dto.getEmail()) && userRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email is already in use: " + dto.getEmail());
        }
        user.setEmail(dto.getEmail().toLowerCase());

        return toDTO(userRepository.save(user));
    }

    /** Maps a {@link User} entity to a {@link UserDTO}, excluding the password. */
    private UserDTO toDTO(User u) {
        return UserDTO.builder()
            .id(u.getId())
            .name(u.getName())
            .email(u.getEmail())
            .role(u.getRole().name())
            // password intentionally omitted from responses
            .build();
    }
}
