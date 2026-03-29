package com.ecommerce.model.entity;

import com.ecommerce.model.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a registered user of the e-commerce platform.
 *
 * <p>Auditing fields ({@code createdAt}, {@code updatedAt}) are populated
 * automatically by Spring Data JPA Auditing. To activate auditing, the
 * application class must be annotated with {@code @EnableJpaAuditing}.
 *
 * <p>Relationship summary:
 * <ul>
 *   <li>One {@code User} has many {@link Order Orders} (bidirectional).</li>
 * </ul>
 */
@Entity
@Table(
    name = "users",
    indexes = {
        // Unique index on email: fast lookup during authentication and prevents duplicates
        @Index(name = "idx_user_email", columnList = "email", unique = true)
    }
)
@EntityListeners(AuditingEntityListener.class)  // activates @CreatedDate / @LastModifiedDate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    /** Auto-generated surrogate primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Full display name of the user. */
    @Column(nullable = false, length = 100)
    private String name;

    /**
     * Unique email address used as the login identifier.
     * Stored in lower-case and indexed for O(log n) look-up.
     */
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /**
     * BCrypt-hashed password.
     * Plain-text passwords must NEVER be persisted – always hash before saving.
     */
    @Column(nullable = false)
    private String password;

    /**
     * Authorisation role.
     * Stored as a string so that new roles can be added without a schema change.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Role role = Role.USER;

    /**
     * Orders placed by this user.
     *
     * <p>Uses {@code LAZY} fetching (default for collections) to avoid loading
     * all orders whenever a user is fetched – this prevents the N+1 problem.
     * Use JOIN FETCH in repository queries where orders are actually needed.
     */
    @OneToMany(
        mappedBy = "user",
        cascade = CascadeType.ALL,   // persisting a user also persists their orders
        orphanRemoval = true,         // deleting a user removes their orders
        fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<Order> orders = new ArrayList<>();

    /** Timestamp of when this record was first inserted. Managed by JPA Auditing. */
    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Timestamp of the most recent update. Managed by JPA Auditing. */
    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
