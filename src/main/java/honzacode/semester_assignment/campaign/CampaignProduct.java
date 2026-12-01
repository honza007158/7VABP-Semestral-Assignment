package honzacode.semester_assignment.campaign;

import honzacode.semester_assignment.product.Product;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

import java.math.BigDecimal;

@Entity
@Table(name = "campaign_products")
class CampaignProduct {

    @EmbeddedId
    private CampaignProductId id = new CampaignProductId();

    @MapsId("campaignId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private Campaign campaign;

    @MapsId("productId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "custom_discount_value", precision = 12, scale = 2)
    private BigDecimal customDiscountValue;

    protected CampaignProduct() {
    }

    CampaignProduct(Campaign campaign, Product product, BigDecimal customDiscountValue) {
        this.campaign = campaign;
        this.product = product;
        this.customDiscountValue = customDiscountValue;
    }

    public Campaign getCampaign() {
        return campaign;
    }

    public Product getProduct() {
        return product;
    }

    public BigDecimal getCustomDiscountValue() {
        return customDiscountValue;
    }
}
