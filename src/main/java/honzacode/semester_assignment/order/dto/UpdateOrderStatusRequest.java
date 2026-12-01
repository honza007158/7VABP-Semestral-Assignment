package honzacode.semester_assignment.order.dto;

import honzacode.semester_assignment.order.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull OrderStatus status
) {
}
