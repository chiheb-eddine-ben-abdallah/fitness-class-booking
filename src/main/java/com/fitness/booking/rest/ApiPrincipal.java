package com.fitness.booking.rest;

import com.fitness.booking.entity.Role;

/**
 * Authenticated principal resolved for a JAX-RS request.
 */
public record ApiPrincipal(Long userId, String email, Role role) {
}
