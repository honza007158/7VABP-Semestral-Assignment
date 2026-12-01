package honzacode.semester_assignment.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long productId,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountApplied,
        Long campaignId,
        BigDecimal lineTotal
) {
}
