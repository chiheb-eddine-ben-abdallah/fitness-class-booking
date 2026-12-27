package com.fitness.booking.rest.dto;

/**
 * Standard JSON error payload returned by the REST API.
 */
public record ErrorDto(
        int status,
        String error,
        String message,
        String timestamp) {
}
