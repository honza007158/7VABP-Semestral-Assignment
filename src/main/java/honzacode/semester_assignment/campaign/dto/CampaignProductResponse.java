package honzacode.semester_assignment.campaign.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record CampaignProductResponse(
        @Schema(example = "42") Long productId,
        @Schema(example = "SKU-123") String productSku,
        @Schema(example = "Arabica coffee beans") String productName,
        @Schema(example = "10.00") BigDecimal customDiscountValue
) {
}
