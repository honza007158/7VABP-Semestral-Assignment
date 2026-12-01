package honzacode.semester_assignment.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderItemRequest(
        @Schema(example = "42") @NotNull @Positive Long productId,
        @Schema(example = "2") @NotNull @Positive Integer quantity
) {
}
