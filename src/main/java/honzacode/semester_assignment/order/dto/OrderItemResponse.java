package honzacode.semester_assignment.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record OrderItemResponse(
        @Schema(example = "1001") Long id,
        @Schema(example = "42") Long productId,
        @Schema(example = "2") int quantity,
        @Schema(example = "19.99") BigDecimal unitPrice,
        @Schema(example = "5.99") BigDecimal discountApplied,
        @Schema(example = "15") Long campaignId,
        @Schema(example = "33.99") BigDecimal lineTotal
) {
}
