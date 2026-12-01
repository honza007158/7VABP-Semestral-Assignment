package honzacode.semester_assignment.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateProductRequest(
        @Schema(example = "SKU-123") @NotBlank @Size(max = 64) String sku,
        @Schema(example = "Arabica coffee beans") @NotBlank @Size(max = 200) String name,
        @Schema(example = "Medium roast, 1 kg bag") @Size(max = 2000) String description,
        @Schema(example = "19.99")
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @Schema(example = "25") @NotNull @PositiveOrZero Integer stockQuantity,
        @Schema(example = "true") @NotNull Boolean active,
        @Schema(example = "12") @NotNull @Positive Long categoryId
) {
}
