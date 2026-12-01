CREATE TABLE campaigns (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    discount_type VARCHAR(12) NOT NULL,
    discount_value DECIMAL(12, 2) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(12) NOT NULL,
    min_order_amount DECIMAL(12, 2),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_campaigns PRIMARY KEY (id),
    CONSTRAINT chk_campaigns_discount_type CHECK (discount_type IN ('PERCENT', 'FIXED')),
    CONSTRAINT chk_campaigns_discount_value CHECK (discount_value > 0),
    CONSTRAINT chk_campaigns_dates CHECK (end_date > start_date),
    CONSTRAINT chk_campaigns_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ENDED')),
    CONSTRAINT chk_campaigns_min_order CHECK (min_order_amount IS NULL OR min_order_amount >= 0)
);

CREATE INDEX idx_campaigns_status_dates ON campaigns (status, start_date, end_date);

CREATE TABLE campaign_products (
    campaign_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    custom_discount_value DECIMAL(12, 2),
    CONSTRAINT pk_campaign_products PRIMARY KEY (campaign_id, product_id),
    CONSTRAINT chk_campaign_products_custom_discount
        CHECK (custom_discount_value IS NULL OR custom_discount_value > 0),
    CONSTRAINT fk_campaign_products_campaign FOREIGN KEY (campaign_id)
        REFERENCES campaigns (id) ON DELETE CASCADE,
    CONSTRAINT fk_campaign_products_product FOREIGN KEY (product_id)
        REFERENCES products (id)
);

CREATE INDEX idx_campaign_products_product_id ON campaign_products (product_id);
