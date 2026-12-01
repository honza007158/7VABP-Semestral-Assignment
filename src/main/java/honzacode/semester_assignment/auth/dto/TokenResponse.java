package honzacode.semester_assignment.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record TokenResponse(
        @Schema(description = "JWT bearer access token.", example = "eyJhbGciOiJIUzI1NiJ9.<payload>.<signature>")
        String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(description = "Token lifetime in seconds.", example = "3600") long expiresIn
) {
}
