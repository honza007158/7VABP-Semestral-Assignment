package honzacode.semester_assignment.campaign;

import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
import honzacode.semester_assignment.campaign.dto.AssignProductsRequest;
import honzacode.semester_assignment.campaign.dto.CampaignResponse;
import honzacode.semester_assignment.campaign.dto.CampaignSummaryResponse;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.UpdateCampaignRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Set;

public interface CampaignService {

    PageResponse<CampaignSummaryResponse> findAll(Pageable pageable, Long productId, String filter);

    default PageResponse<CampaignSummaryResponse> findAll(Pageable pageable, Long productId) {
        return findAll(pageable, productId, null);
    }

    CampaignResponse findById(Long id);

    CampaignResponse create(CreateCampaignRequest request);

    CampaignResponse update(Long id, UpdateCampaignRequest request);

    void delete(Long id);

    CampaignResponse assignProducts(Long id, AssignProductsRequest request);

    void removeProduct(Long id, Long productId);

    CampaignResponse activate(Long id);

    List<CampaignSummaryResponse> findActive();

    List<ActiveDiscount> findActiveDiscounts(Set<Long> productIds);
}
