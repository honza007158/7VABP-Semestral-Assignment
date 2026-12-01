package honzacode.semester_assignment.customer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
        @Schema(example = "Ada") @NotBlank @Size(max = 100) String firstName,
        @Schema(example = "Lovelace") @NotBlank @Size(max = 100) String lastName,
        @Schema(example = "ada@example.com") @NotBlank @Email @Size(max = 255) String email
) {
    public CreateCustomerRequest {
        if (email != null) {
            email = email.trim();
        }
    }
}
