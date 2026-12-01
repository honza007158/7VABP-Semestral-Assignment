package honzacode.semester_assignment.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @Schema(example = "7") @NotNull @Positive Long customerId,
        @Schema(example = "[{\"productId\":42,\"quantity\":2}]")
        @NotEmpty @Size(max = 100) List<@NotNull @Valid CreateOrderItemRequest> items
) {
}
