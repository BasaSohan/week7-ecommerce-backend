package com.ecommerce.repository;

import com.ecommerce.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Data-access layer for {@link User} entities.
 *
 * <p>Spring Data JPA generates implementations for all method signatures at
 * startup, deriving the SQL from the method name or from the {@code @Query}
 * annotation. No implementation class is needed.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by their unique email address.
     *
     * <p>Used by the authentication service to load the user during login.
     * The {@code idx_user_email} index on the {@code users} table ensures
     * O(log n) look-up performance.
     *
     * @param email the email address to search for (case-sensitive)
     * @return an {@code Optional} containing the user, or empty if not found
     */
    Optional<User> findByEmail(String email);

    /**
     * Checks whether a user already exists with the given email.
     *
     * <p>Used during registration to enforce the uniqueness constraint at the
     * application level before hitting the database unique index, which provides
     * a cleaner validation error message.
     *
     * @param email the email address to check
     * @return {@code true} if a user with that email is already registered
     */
    boolean existsByEmail(String email);

    /**
     * Fetches a user together with all their orders in a single SQL JOIN query.
     *
     * <p>Without the JOIN FETCH, accessing {@code user.getOrders()} after this
     * call would trigger an additional SELECT for each order (the N+1 problem).
     * JOIN FETCH collapses that into a single round-trip.
     *
     * @param id the user's primary key
     * @return the user with orders populated, or empty if no such user
     */
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.orders WHERE u.id = :id")
    Optional<User> findByIdWithOrders(Long id);
}
