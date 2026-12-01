package honzacode.semester_assignment.order;

import java.math.BigDecimal;

record PricedOrderItem(
        Long productId,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal discountApplied,
        Long campaignId
) {
}
