package honzacode.semester_assignment.campaign.dto;

import honzacode.semester_assignment.campaign.CampaignStatus;
import honzacode.semester_assignment.campaign.DiscountType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CampaignResponse(
        Long id,
        String name,
        String description,
        DiscountType discountType,
        BigDecimal discountValue,
        LocalDate startDate,
        LocalDate endDate,
        CampaignStatus status,
        BigDecimal minOrderAmount,
        List<CampaignProductResponse> products,
        Instant createdAt,
        Instant updatedAt
) {

    public CampaignResponse {
        products = List.copyOf(products);
    }
}
