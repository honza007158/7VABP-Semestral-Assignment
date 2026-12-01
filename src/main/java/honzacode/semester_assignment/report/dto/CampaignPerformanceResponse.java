package honzacode.semester_assignment.report.dto;

import java.math.BigDecimal;

public record CampaignPerformanceResponse(
        Long campaignId,
        String campaignName,
        long itemsSold,
        BigDecimal totalDiscountGiven
) {
}
