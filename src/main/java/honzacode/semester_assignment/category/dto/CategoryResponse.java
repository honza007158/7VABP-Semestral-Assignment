package honzacode.semester_assignment.category.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record CategoryResponse(
        @Schema(example = "42") Long id,
        @Schema(example = "Coffee") String name,
        @Schema(example = "Coffee and tea products") String description,
        @Schema(example = "12") Long parentId,
        @Schema(example = "Beverages") String parentName
) {
}
