package honzacode.semester_assignment.report;

import honzacode.semester_assignment.report.dto.CampaignPerformanceResponse;

import java.util.List;

public interface ReportService {

    List<CampaignPerformanceResponse> findCampaignPerformance();
}
