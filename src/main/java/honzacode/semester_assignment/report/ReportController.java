package honzacode.semester_assignment.report;

import honzacode.semester_assignment.report.dto.CampaignPerformanceResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/campaign-performance")
    public List<CampaignPerformanceResponse> campaignPerformance() {
        return reportService.findCampaignPerformance();
    }
}
