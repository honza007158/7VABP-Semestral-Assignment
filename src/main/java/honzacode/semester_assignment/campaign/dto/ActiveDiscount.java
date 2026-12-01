package honzacode.semester_assignment.campaign.dto;

import honzacode.semester_assignment.campaign.DiscountType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record ActiveDiscount(
        @Schema(example = "15") Long campaignId,
        @Schema(example = "Spring promotion") String campaignName,
        @Schema(example = "42") Long productId,
        @Schema(example = "PERCENT") DiscountType discountType,
        @Schema(example = "15.00") BigDecimal discountValue,
        @Schema(example = "10.00") BigDecimal customDiscountValue,
        @Schema(example = "50.00") BigDecimal minOrderAmount
) {
}
