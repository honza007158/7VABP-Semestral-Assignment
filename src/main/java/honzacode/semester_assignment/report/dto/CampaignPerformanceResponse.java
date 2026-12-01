package honzacode.semester_assignment.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record CampaignPerformanceResponse(
        @Schema(example = "15") Long campaignId,
        @Schema(example = "Spring promotion") String campaignName,
        @Schema(example = "42") long itemsSold,
        @Schema(example = "125.50") BigDecimal totalDiscountGiven
) {
}
