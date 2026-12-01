package honzacode.semester_assignment.campaign.dto;

import honzacode.semester_assignment.campaign.CampaignStatus;
import honzacode.semester_assignment.campaign.DiscountType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CampaignResponse(
        @Schema(example = "15") Long id,
        @Schema(example = "Spring promotion") String name,
        @Schema(example = "Discount on selected coffee products") String description,
        @Schema(example = "PERCENT") DiscountType discountType,
        @Schema(example = "15.00") BigDecimal discountValue,
        @Schema(example = "2026-04-01") LocalDate startDate,
        @Schema(example = "2026-04-30") LocalDate endDate,
        @Schema(example = "ACTIVE") CampaignStatus status,
        @Schema(example = "50.00") BigDecimal minOrderAmount,
        @Schema(example = "[{\"productId\":42,\"productSku\":\"SKU-123\"}]")
        List<CampaignProductResponse> products,
        @Schema(example = "2026-03-20T08:00:00Z") Instant createdAt,
        @Schema(example = "2026-03-20T08:00:00Z") Instant updatedAt
) {

    public CampaignResponse {
        products = List.copyOf(products);
    }
}
