package honzacode.semester_assignment.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Schema(example = "cashier@example.com")
        @NotBlank @Email @Size(max = 255) String email,
        @Schema(example = "ChangeMe123456!")
        @NotBlank @Size(min = 12, max = 72) String password
) {
    public RegisterRequest {
        if (email != null) {
            email = email.trim();
        }
    }
}
