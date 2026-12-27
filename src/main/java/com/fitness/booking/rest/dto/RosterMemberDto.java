package com.fitness.booking.rest.dto;

/**
 * Member entry inside a class roster or waitlist.
 */
public record RosterMemberDto(
        Long memberId,
        String fullName,
        String email,
        String timestamp,
        Integer position) {
}
