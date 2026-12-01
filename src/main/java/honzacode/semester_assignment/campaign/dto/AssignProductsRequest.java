package honzacode.semester_assignment.campaign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AssignProductsRequest(
        @Schema(example = "[{\"productId\":42,\"customDiscountValue\":10.00}]")
        @NotEmpty @Size(max = 100) List<@NotNull @Valid ProductAssignmentRequest> products
) {
}
