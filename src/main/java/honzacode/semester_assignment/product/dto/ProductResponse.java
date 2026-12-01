package honzacode.semester_assignment.product.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        int stockQuantity,
        boolean active,
        Long categoryId,
        String categoryName,
        Set<String> tags,
        long version,
        Instant createdAt,
        Instant updatedAt
) {

    public ProductResponse {
        tags = Set.copyOf(tags);
    }
}
