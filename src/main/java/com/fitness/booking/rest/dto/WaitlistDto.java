package com.fitness.booking.rest.dto;

/**
 * Waitlist entry response DTO.
 */
public record WaitlistDto(
        Long id,
        Long classId,
        String classTitle,
        Long memberId,
        String memberName,
        String joinedAt,
        int position) {
}
