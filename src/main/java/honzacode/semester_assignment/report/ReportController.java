package honzacode.semester_assignment.report;

import honzacode.semester_assignment.report.dto.CampaignPerformanceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Read-only business performance reports.")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/campaign-performance")
    @Operation(summary = "Get paid item sales and discounts per campaign.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Campaign performance report returned."),
            @ApiResponse(responseCode = "401", description = "Authentication is required.")
    })
    public List<CampaignPerformanceResponse> campaignPerformance() {
        return reportService.findCampaignPerformance();
    }
}
