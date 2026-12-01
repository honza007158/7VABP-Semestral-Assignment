package honzacode.semester_assignment.campaign;

import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
import honzacode.semester_assignment.campaign.dto.AssignProductsRequest;
import honzacode.semester_assignment.campaign.dto.CampaignResponse;
import honzacode.semester_assignment.campaign.dto.CampaignSummaryResponse;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.ProductAssignmentRequest;
import honzacode.semester_assignment.campaign.dto.UpdateCampaignRequest;
import honzacode.semester_assignment.product.Product;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.web.PageResponse;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
class CampaignServiceImpl implements CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignMapper campaignMapper;
    private final ProductService productService;
    private final EntityManager entityManager;

    CampaignServiceImpl(
            CampaignRepository campaignRepository,
            CampaignMapper campaignMapper,
            ProductService productService,
            EntityManager entityManager) {
        this.campaignRepository = campaignRepository;
        this.campaignMapper = campaignMapper;
        this.productService = productService;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CampaignSummaryResponse> findAll(Pageable pageable, Long productId) {
        if (productId != null && productId <= 0) {
            throw new BadRequestException("Product ID must be greater than zero.");
        }
        var campaigns = productId == null
                ? campaignRepository.findAll(pageable)
                : campaignRepository.findPageByProductId(productId, pageable);
        return PageResponse.from(campaigns.map(campaignMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public CampaignResponse findById(Long id) {
        return campaignMapper.toResponse(getCampaign(id));
    }

    @Override
    @Transactional
    public CampaignResponse create(CreateCampaignRequest request) {
        validateCampaignValues(
                request.discountType(), request.discountValue(),
                request.startDate(), request.endDate(), request.minOrderAmount());
        Campaign campaign = campaignMapper.toEntity(request);
        campaign.setName(request.name().trim());
        return campaignMapper.toResponse(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional
    public CampaignResponse update(Long id, UpdateCampaignRequest request) {
        Campaign campaign = getCampaign(id);
        requireDraft(campaign);
        validateCampaignValues(
                request.discountType(), request.discountValue(),
                request.startDate(), request.endDate(), request.minOrderAmount());
        campaignMapper.updateEntity(request, campaign);
        campaign.setName(request.name().trim());
        return campaignMapper.toResponse(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Campaign campaign = getCampaign(id);
        requireDraft(campaign);
        campaignRepository.delete(campaign);
        campaignRepository.flush();
    }

    @Override
    @Transactional
    public CampaignResponse assignProducts(Long id, AssignProductsRequest request) {
        Campaign campaign = getCampaign(id);
        requireDraft(campaign);
        Set<Long> requestProductIds = new HashSet<>();

        for (ProductAssignmentRequest assignment : request.products()) {
            Long productId = assignment.productId();
            if (!requestProductIds.add(productId)) {
                throw new BadRequestException("A product can only be assigned once per request.");
            }
            if (campaign.containsProduct(productId)) {
                throw new ConflictException("Product " + productId + " is already assigned to this campaign.");
            }
            validateCustomDiscount(campaign.getDiscountType(), assignment.customDiscountValue());
            ProductResponse product = productService.findById(productId);
            if (!product.active()) {
                throw new ConflictException("Inactive products cannot be assigned to campaigns.");
            }
            Product productReference = entityManager.getReference(Product.class, productId);
            campaign.addProduct(new CampaignProduct(campaign, productReference, assignment.customDiscountValue()));
        }

        return campaignMapper.toResponse(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional
    public void removeProduct(Long id, Long productId) {
        Campaign campaign = getCampaign(id);
        requireDraft(campaign);
        if (!campaign.removeProduct(productId)) {
            throw new NotFoundException("Product " + productId + " is not assigned to campaign " + id + ".");
        }
        campaignRepository.saveAndFlush(campaign);
    }

    @Override
    @Transactional
    public CampaignResponse activate(Long id) {
        Campaign campaign = getCampaign(id);
        if (campaign.getStatus() != CampaignStatus.DRAFT) {
            throw new ConflictException("Only draft campaigns can be activated.");
        }
        if (campaign.getEndDate().isBefore(LocalDate.now())) {
            throw new ConflictException("An expired campaign cannot be activated.");
        }
        campaign.setStatus(CampaignStatus.ACTIVE);
        return campaignMapper.toResponse(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CampaignSummaryResponse> findActive() {
        return campaignRepository.findActiveOn(CampaignStatus.ACTIVE, LocalDate.now())
                .stream()
                .map(campaignMapper::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActiveDiscount> findActiveDiscounts(Set<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }
        List<ActiveDiscount> discounts = new ArrayList<>();
        for (Campaign campaign : campaignRepository.findActiveContainingProducts(
                CampaignStatus.ACTIVE, LocalDate.now(), productIds)) {
            campaign.getProducts().stream()
                    .filter(link -> productIds.contains(link.getProduct().getId()))
                    .map(link -> new ActiveDiscount(
                            campaign.getId(),
                            campaign.getName(),
                            link.getProduct().getId(),
                            campaign.getDiscountType(),
                            campaign.getDiscountValue(),
                            link.getCustomDiscountValue(),
                            campaign.getMinOrderAmount()))
                    .forEach(discounts::add);
        }
        return List.copyOf(discounts);
    }

    private Campaign getCampaign(Long id) {
        return campaignRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Campaign " + id + " was not found."));
    }

    private void requireDraft(Campaign campaign) {
        if (campaign.getStatus() != CampaignStatus.DRAFT) {
            throw new ConflictException("Only draft campaigns can be modified or deleted.");
        }
    }

    private void validateCampaignValues(
            DiscountType discountType,
            BigDecimal discountValue,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal minOrderAmount) {
        if (discountType == null || discountValue == null || startDate == null || endDate == null) {
            throw new BadRequestException("Discount type, value, start date, and end date are required.");
        }
        if (!endDate.isAfter(startDate)) {
            throw new BadRequestException("Campaign end date must be after its start date.");
        }
        if (discountType == DiscountType.PERCENT && discountValue.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Percentage discounts cannot exceed 100.");
        }
        if (minOrderAmount != null && minOrderAmount.signum() < 0) {
            throw new BadRequestException("Minimum order amount cannot be negative.");
        }
    }

    private void validateCustomDiscount(DiscountType discountType, BigDecimal customDiscountValue) {
        if (customDiscountValue == null) {
            return;
        }
        if (customDiscountValue.signum() <= 0) {
            throw new BadRequestException("Custom discount value must be greater than zero.");
        }
        if (discountType == DiscountType.PERCENT
                && customDiscountValue.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Percentage discounts cannot exceed 100.");
        }
    }
}
