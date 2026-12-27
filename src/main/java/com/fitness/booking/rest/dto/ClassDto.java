package com.fitness.booking.rest.dto;

/**
 * Public class schedule representation (never exposes JPA entities).
 */
public record ClassDto(
        Long id,
        String title,
        String description,
        String instructorName,
        String roomName,
        String startTime,
        String endTime,
        int capacity,
        long confirmedCount,
        long waitlistCount,
        long spotsRemaining) {
}
