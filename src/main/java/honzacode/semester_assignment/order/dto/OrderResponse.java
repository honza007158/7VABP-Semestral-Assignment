package honzacode.semester_assignment.order.dto;

import honzacode.semester_assignment.order.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        @Schema(example = "501") Long id,
        @Schema(example = "7") Long customerId,
        @Schema(example = "3") Long createdBy,
        @Schema(example = "NEW") OrderStatus status,
        @Schema(example = "33.99") BigDecimal totalAmount,
        @Schema(example = "5.99") BigDecimal totalDiscount,
        @Schema(example = "[{\"productId\":42,\"quantity\":2,\"unitPrice\":19.99}]")
        List<OrderItemResponse> items,
        @Schema(example = "2026-04-15T10:30:00Z") Instant createdAt
) {

    public OrderResponse {
        items = List.copyOf(items);
    }
}
