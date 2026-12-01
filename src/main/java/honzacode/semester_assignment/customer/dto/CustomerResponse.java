package honzacode.semester_assignment.customer.dto;

import java.time.Instant;

public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        long loyaltyPoints,
        Instant registeredAt
) {
}
