package honzacode.semester_assignment.campaign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProductAssignmentRequest(
        @Schema(example = "42") @NotNull @Positive Long productId,
        @Schema(example = "10.00")
        @Positive @Digits(integer = 10, fraction = 2) BigDecimal customDiscountValue
) {
}
