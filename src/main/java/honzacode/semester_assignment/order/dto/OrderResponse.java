package honzacode.semester_assignment.order.dto;

import honzacode.semester_assignment.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long customerId,
        Long createdBy,
        OrderStatus status,
        BigDecimal totalAmount,
        BigDecimal totalDiscount,
        List<OrderItemResponse> items,
        Instant createdAt
) {

    public OrderResponse {
        items = List.copyOf(items);
    }
}
