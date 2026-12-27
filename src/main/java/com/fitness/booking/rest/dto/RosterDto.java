package com.fitness.booking.rest.dto;

import java.util.List;

/**
 * Class roster response DTO for instructors and administrators.
 */
public record RosterDto(
        Long classId,
        String classTitle,
        int capacity,
        int confirmedCount,
        List<RosterMemberDto> confirmedMembers,
        List<RosterMemberDto> waitlist) {
}
