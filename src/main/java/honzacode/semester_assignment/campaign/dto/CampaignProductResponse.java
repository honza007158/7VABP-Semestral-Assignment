package honzacode.semester_assignment.campaign.dto;

import java.math.BigDecimal;

public record CampaignProductResponse(
        Long productId,
        String productSku,
        String productName,
        BigDecimal customDiscountValue
) {
}
