package honzacode.semester_assignment.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

public record ProductResponse(
        @Schema(example = "42") Long id,
        @Schema(example = "SKU-123") String sku,
        @Schema(example = "Arabica coffee beans") String name,
        @Schema(example = "Medium roast, 1 kg bag") String description,
        @Schema(example = "19.99") BigDecimal price,
        @Schema(example = "25") int stockQuantity,
        @Schema(example = "true") boolean active,
        @Schema(example = "12") Long categoryId,
        @Schema(example = "Coffee") String categoryName,
        @Schema(example = "[\"sale\",\"coffee\"]") Set<String> tags,
        @Schema(example = "3") long version,
        @Schema(example = "2026-04-15T10:30:00Z") Instant createdAt,
        @Schema(example = "2026-04-15T10:30:00Z") Instant updatedAt
) {

    public ProductResponse {
        tags = Set.copyOf(tags);
    }
}
