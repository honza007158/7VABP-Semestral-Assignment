package honzacode.semester_assignment.campaign.dto;

import honzacode.semester_assignment.campaign.DiscountType;

import java.math.BigDecimal;

public record ActiveDiscount(
        Long campaignId,
        String campaignName,
        Long productId,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal customDiscountValue,
        BigDecimal minOrderAmount
) {
}
