package com.bookingsystem.entity;

/**
 * System roles. USER has read-only access to resources and manages only their own
 * reservations. ADMIN has full CRUD access to resources and all reservations.
 */
public enum Role {
    ADMIN,
    USER
}
