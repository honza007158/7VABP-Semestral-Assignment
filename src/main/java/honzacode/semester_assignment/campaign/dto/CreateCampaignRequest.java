package honzacode.semester_assignment.campaign.dto;

import honzacode.semester_assignment.campaign.DiscountType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateCampaignRequest(
        @Schema(example = "Spring promotion") @NotBlank @Size(max = 150) String name,
        @Schema(example = "Discount on selected coffee products") @Size(max = 2000) String description,
        @Schema(example = "PERCENT") @NotNull DiscountType discountType,
        @Schema(example = "15.00")
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal discountValue,
        @Schema(example = "2026-04-01") @NotNull LocalDate startDate,
        @Schema(example = "2026-04-30") @NotNull LocalDate endDate,
        @Schema(example = "50.00") @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal minOrderAmount
) {
}
