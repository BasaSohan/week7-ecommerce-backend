package com.ecommerce.model.enums;

/**
 * Roles available to a registered user.
 *
 * <ul>
 *   <li>{@link #USER}  – standard customer; can browse, order, and manage their own profile.</li>
 *   <li>{@link #ADMIN} – privileged operator; can manage product catalogue and view all orders.</li>
 * </ul>
 */
public enum Role {
    USER,
    ADMIN
}
