package honzacode.semester_assignment.report;

import honzacode.semester_assignment.report.dto.CampaignPerformanceResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class ReportServiceImpl implements ReportService {

    private final CampaignPerformanceQuery campaignPerformanceQuery;

    ReportServiceImpl(CampaignPerformanceQuery campaignPerformanceQuery) {
        this.campaignPerformanceQuery = campaignPerformanceQuery;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CampaignPerformanceResponse> findCampaignPerformance() {
        return List.copyOf(campaignPerformanceQuery.findCampaignPerformance());
    }
}
