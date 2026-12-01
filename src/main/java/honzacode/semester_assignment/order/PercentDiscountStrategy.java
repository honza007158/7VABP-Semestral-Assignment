package honzacode.semester_assignment.order;

import honzacode.semester_assignment.campaign.DiscountType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
class PercentDiscountStrategy implements DiscountStrategy {

    @Override
    public DiscountType type() {
        return DiscountType.PERCENT;
    }

    @Override
    public BigDecimal calculate(BigDecimal unitPrice, BigDecimal discountValue) {
        return unitPrice.multiply(discountValue)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .min(unitPrice);
    }
}
