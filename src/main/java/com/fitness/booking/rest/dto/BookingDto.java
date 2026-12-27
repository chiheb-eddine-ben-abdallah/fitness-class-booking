package com.fitness.booking.rest.dto;

/**
 * Booking response DTO.
 */
public record BookingDto(
        Long id,
        Long classId,
        String classTitle,
        Long memberId,
        String memberName,
        String status,
        String bookedAt) {
}
