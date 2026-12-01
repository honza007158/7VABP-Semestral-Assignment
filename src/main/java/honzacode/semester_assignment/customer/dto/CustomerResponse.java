package honzacode.semester_assignment.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record CustomerResponse(
        @Schema(example = "42") Long id,
        @Schema(example = "Ada") String firstName,
        @Schema(example = "Lovelace") String lastName,
        @Schema(example = "ada@example.com") String email,
        @Schema(example = "125") long loyaltyPoints,
        @Schema(example = "2026-04-15T10:30:00Z") Instant registeredAt
) {
}
