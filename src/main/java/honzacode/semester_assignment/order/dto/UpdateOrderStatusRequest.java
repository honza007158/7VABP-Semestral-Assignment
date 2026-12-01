package honzacode.semester_assignment.order.dto;

import honzacode.semester_assignment.order.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @Schema(example = "PAID") @NotNull OrderStatus status
) {
}
