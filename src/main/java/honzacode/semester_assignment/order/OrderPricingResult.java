package honzacode.semester_assignment.order;

import java.math.BigDecimal;
import java.util.List;

record OrderPricingResult(
        BigDecimal totalAmount,
        BigDecimal totalDiscount,
        List<PricedOrderItem> items
) {
}
