package honzacode.semester_assignment.campaign;

import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.CampaignResponse;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.filter.FilterService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CampaignServiceTest {

    private final CampaignRepository campaignRepository = mock(CampaignRepository.class);
    private final CampaignMapper campaignMapper = mock(CampaignMapper.class);
    private final ProductService productService = mock(ProductService.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final FilterService filterService = mock(FilterService.class);
    private CampaignServiceImpl campaignService;

    @BeforeEach
    void setUp() {
        campaignService = new CampaignServiceImpl(
                campaignRepository, campaignMapper, productService, entityManager, filterService);
    }

    @Test
    void createRejectsInvalidDatesPercentagesAndMinimumOrderAmounts() {
        LocalDate today = LocalDate.now();

        assertThrows(BadRequestException.class, () -> campaignService.create(request(
                DiscountType.PERCENT, "10.00", today, today, BigDecimal.ZERO)));
        assertThrows(BadRequestException.class, () -> campaignService.create(request(
                DiscountType.PERCENT, "100.01", today, today.plusDays(1), BigDecimal.ZERO)));
        assertThrows(BadRequestException.class, () -> campaignService.create(request(
                DiscountType.FIXED, "5.00", today, today.plusDays(1), new BigDecimal("-0.01"))));
    }

    @Test
    void createTrimsCampaignName() {
        Campaign campaign = new Campaign();
        CreateCampaignRequest request = request(
                DiscountType.FIXED, "0.01", LocalDate.now(), LocalDate.now().plusDays(1), BigDecimal.ZERO);
        when(campaignMapper.toEntity(request)).thenReturn(campaign);
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);

        campaignService.create(request);

        assertEquals("Campaign name", campaign.getName());
    }

    @Test
    void createAcceptsMaximumPercentageAndReturnsSavedCampaignResponse() {
        Campaign campaign = new Campaign();
        LocalDate today = LocalDate.now();
        CampaignResponse response = campaignResponse(41L, CampaignStatus.DRAFT);
        CreateCampaignRequest request = request(
                DiscountType.PERCENT, "100.00", today, today.plusDays(1), BigDecimal.ZERO);
        when(campaignMapper.toEntity(request)).thenReturn(campaign);
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        assertEquals(response, campaignService.create(request));
    }

    @Test
    void activationAcceptsCampaignEndingToday() {
        Campaign campaign = new Campaign();
        campaign.setEndDate(LocalDate.now());
        CampaignResponse response = campaignResponse(31L, CampaignStatus.ACTIVE);
        when(campaignRepository.findById(31L)).thenReturn(Optional.of(campaign));
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        assertEquals(response, campaignService.activate(31L));

        assertEquals(CampaignStatus.ACTIVE, campaign.getStatus());
    }

    private CampaignResponse campaignResponse(long id, CampaignStatus status) {
        return new CampaignResponse(
                id,
                "Campaign name",
                null,
                DiscountType.PERCENT,
                new BigDecimal("10.00"),
                LocalDate.now(),
                LocalDate.now().plusDays(1),
                status,
                BigDecimal.ZERO,
                List.of(),
                null,
                null);
    }

    private CreateCampaignRequest request(
            DiscountType type,
            String value,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal minimum) {
        return new CreateCampaignRequest(
                " Campaign name ", null, type, new BigDecimal(value), startDate, endDate, minimum);
    }
}
