package honzacode.semester_assignment.campaign.dto;

import honzacode.semester_assignment.campaign.CampaignStatus;
import honzacode.semester_assignment.campaign.DiscountType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CampaignSummaryResponse(
        Long id,
        String name,
        String description,
        DiscountType discountType,
        BigDecimal discountValue,
        LocalDate startDate,
        LocalDate endDate,
        CampaignStatus status,
        BigDecimal minOrderAmount,
        Instant createdAt,
        Instant updatedAt
) {
}
