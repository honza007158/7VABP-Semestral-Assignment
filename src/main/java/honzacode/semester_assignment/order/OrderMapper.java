package honzacode.semester_assignment.order;

import honzacode.semester_assignment.order.dto.OrderItemResponse;
import honzacode.semester_assignment.order.dto.OrderResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
class OrderMapper {

    OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getDiscountApplied(),
                        item.getCampaignId(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                                .subtract(item.getDiscountApplied())))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getCreatedBy(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getTotalDiscount(),
                items,
                order.getCreatedAt());
    }
}
