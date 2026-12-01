package honzacode.semester_assignment.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ReplaceProductTagsRequest(
        @Schema(example = "[\"sale\",\"coffee\"]")
        @NotNull @Size(max = 50) Set<@NotBlank @Size(max = 64) String> tags
) {
}
