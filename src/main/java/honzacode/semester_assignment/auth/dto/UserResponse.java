package honzacode.semester_assignment.auth.dto;

import honzacode.semester_assignment.auth.UserRole;

import java.time.Instant;

public record UserResponse(
        Long id,
        String email,
        UserRole role,
        Instant createdAt
) {
}
