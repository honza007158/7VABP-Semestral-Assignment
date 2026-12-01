package honzacode.semester_assignment.order;

import honzacode.semester_assignment.campaign.DiscountType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
class FixedDiscountStrategy implements DiscountStrategy {

    @Override
    public DiscountType type() {
        return DiscountType.FIXED;
    }

    @Override
    public BigDecimal calculate(BigDecimal unitPrice, BigDecimal discountValue) {
        return discountValue.min(unitPrice);
    }
}
