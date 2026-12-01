package honzacode.semester_assignment.campaign;

import honzacode.semester_assignment.campaign.dto.CampaignProductResponse;
import honzacode.semester_assignment.campaign.dto.CampaignResponse;
import honzacode.semester_assignment.campaign.dto.CampaignSummaryResponse;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.UpdateCampaignRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
interface CampaignMapper {

    CampaignSummaryResponse toSummary(Campaign campaign);

    @Mapping(target = "products", source = "products")
    CampaignResponse toResponse(Campaign campaign);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    CampaignProductResponse toProductResponse(CampaignProduct product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Campaign toEntity(CreateCampaignRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(UpdateCampaignRequest request, @MappingTarget Campaign campaign);
}
