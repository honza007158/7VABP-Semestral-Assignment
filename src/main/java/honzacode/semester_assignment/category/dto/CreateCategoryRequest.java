package honzacode.semester_assignment.category.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @Schema(example = "Coffee") @NotBlank @Size(max = 100) String name,
        @Schema(example = "Coffee and tea products") @Size(max = 2000) String description,
        @Schema(example = "12") @Positive Long parentId
) {
}
