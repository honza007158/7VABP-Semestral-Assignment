package honzacode.semester_assignment.order;

import honzacode.semester_assignment.campaign.DiscountType;

import java.math.BigDecimal;

interface DiscountStrategy {

    DiscountType type();

    BigDecimal calculate(BigDecimal unitPrice, BigDecimal discountValue);
}
