package honzacode.semester_assignment.campaign;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
class CampaignProductId implements Serializable {

    @Column(name = "campaign_id")
    private Long campaignId;

    @Column(name = "product_id")
    private Long productId;

    protected CampaignProductId() {
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CampaignProductId that)) {
            return false;
        }
        return Objects.equals(campaignId, that.campaignId)
                && Objects.equals(productId, that.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(campaignId, productId);
    }
}
