package honzacode.semester_assignment.campaign.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProductAssignmentRequest(
        @NotNull @Positive Long productId,
        @Positive @Digits(integer = 10, fraction = 2) BigDecimal customDiscountValue
) {
}
