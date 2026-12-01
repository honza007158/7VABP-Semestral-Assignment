package honzacode.semester_assignment.campaign;

import honzacode.semester_assignment.campaign.dto.AssignProductsRequest;
import honzacode.semester_assignment.campaign.dto.CampaignResponse;
import honzacode.semester_assignment.campaign.dto.CampaignSummaryResponse;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.UpdateCampaignRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import honzacode.semester_assignment.shared.web.PageableUtils;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/campaigns")
@Tag(name = "Campaigns", description = "Promotional campaign lifecycle and product assignments.")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @GetMapping
    @Operation(summary = "List campaigns with pagination, filtering, and optional product matching.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Campaign page returned."),
            @ApiResponse(responseCode = "400", description = "The filter or query parameters are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required.")
    })
    public PageResponse<CampaignSummaryResponse> findAll(
            @PageableDefault(size = 20, sort = "name") Pageable pageable,
            @Parameter(description = "Restrict results to campaigns assigned to this product.", example = "42")
            @RequestParam(required = false) Long productId,
            @Parameter(
                    description = "Filter using typed comparisons, parentheses, AND, and OR.",
                    example = "status in (ACTIVE,DRAFT) AND discountValue ge 10")
            @RequestParam(required = false) String filter) {
        return campaignService.findAll(PageableUtils.limitPageSize(pageable), productId, filter);
    }

    @GetMapping("/active")
    @Operation(summary = "List campaigns active today.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Active campaigns returned."),
            @ApiResponse(responseCode = "401", description = "Authentication is required.")
    })
    public List<CampaignSummaryResponse> findActive() {
        return campaignService.findActive();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a campaign with its assigned products.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Campaign returned."),
            @ApiResponse(responseCode = "400", description = "The campaign ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "404", description = "Campaign not found.")
    })
    public CampaignResponse findById(@PathVariable Long id) {
        return campaignService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Create a draft campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Campaign created."),
            @ApiResponse(responseCode = "400", description = "The request or campaign dates are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required.")
    })
    public ResponseEntity<CampaignResponse> create(@Valid @RequestBody CreateCampaignRequest request) {
        CampaignResponse response = campaignService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Replace a draft campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Campaign updated."),
            @ApiResponse(responseCode = "400", description = "The request or campaign dates are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Campaign not found."),
            @ApiResponse(responseCode = "409", description = "Only draft campaigns can be modified.")
    })
    public CampaignResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCampaignRequest request) {
        return campaignService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a draft campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Campaign deleted."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Campaign not found."),
            @ApiResponse(responseCode = "409", description = "Only draft campaigns can be deleted.")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        campaignService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/products")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Assign products to a draft campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Products assigned."),
            @ApiResponse(responseCode = "400", description = "The assignment request is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Campaign or product not found."),
            @ApiResponse(responseCode = "409", description = "The campaign or assignment conflicts with current state.")
    })
    public CampaignResponse assignProducts(
            @PathVariable Long id,
            @Valid @RequestBody AssignProductsRequest request) {
        return campaignService.assignProducts(id, request);
    }

    @DeleteMapping("/{id}/products/{productId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Remove a product from a draft campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product assignment removed."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Campaign or assignment not found."),
            @ApiResponse(responseCode = "409", description = "Only draft campaigns can be modified.")
    })
    public ResponseEntity<Void> removeProduct(@PathVariable Long id, @PathVariable Long productId) {
        campaignService.removeProduct(id, productId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Activate a draft campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Campaign activated."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Campaign not found."),
            @ApiResponse(responseCode = "409", description = "The campaign cannot be activated.")
    })
    public CampaignResponse activate(@PathVariable Long id) {
        return campaignService.activate(id);
    }
}
