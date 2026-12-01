package honzacode.semester_assignment.auth.dto;

import honzacode.semester_assignment.auth.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record UserResponse(
        @Schema(example = "42") Long id,
        @Schema(example = "cashier@example.com") String email,
        @Schema(example = "CASHIER") UserRole role,
        @Schema(example = "2026-04-15T10:30:00Z") Instant createdAt
) {
}
