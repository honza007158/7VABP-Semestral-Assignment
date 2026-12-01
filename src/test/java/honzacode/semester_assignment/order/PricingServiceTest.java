package honzacode.semester_assignment.order;

import honzacode.semester_assignment.campaign.DiscountType;
import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
import honzacode.semester_assignment.order.dto.CreateOrderItemRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingServiceTest {

    private static final BigDecimal MAX_ORDER_TOTAL = new BigDecimal("9999999999.99");

    private final PricingService pricingService = new PricingService(
            List.of(new FixedDiscountStrategy(), new PercentDiscountStrategy()));

    @Test
    void pricesItemsWithoutCampaigns() {
        OrderPricingResult result = price(
                List.of(item(1, 2)),
                Map.of(1L, product(1, "10.00")),
                List.of());

        assertEquals(new BigDecimal("20.00"), result.totalAmount());
        assertEquals(new BigDecimal("0.00"), result.totalDiscount());
        assertEquals(new BigDecimal("0.00"), result.items().get(0).discountApplied());
        assertNull(result.items().get(0).campaignId());
    }

    @ParameterizedTest
    @CsvSource({
            "99.99, 100.00, 0.00",
            "100.00, 100.00, 10.00",
            "100.01, 100.00, 10.00"
    })
    void appliesCampaignAtSubtotalMinimumBoundary(
            String subtotalText,
            String minimumText,
            String expectedDiscountText) {
        OrderPricingResult result = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, subtotalText)),
                List.of(discount(5, 1, DiscountType.FIXED, "10.00", null, minimumText)));

        assertEquals(new BigDecimal(expectedDiscountText), result.totalDiscount());
        assertEquals(new BigDecimal(subtotalText).subtract(new BigDecimal(expectedDiscountText)), result.totalAmount());
    }

    @Test
    void usesCustomCampaignValueInsteadOfDefaultValue() {
        OrderPricingResult result = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, "20.00")),
                List.of(discount(7, 1, DiscountType.FIXED, "3.00", "6.00", null)));

        assertEquals(new BigDecimal("6.00"), result.totalDiscount());
        assertEquals(Long.valueOf(7), result.items().get(0).campaignId());
    }

    @Test
    void capsFixedDiscountAtTheProductPrice() {
        OrderPricingResult result = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, "4.00")),
                List.of(discount(7, 1, DiscountType.FIXED, "9.00", null, null)));

        assertEquals(new BigDecimal("4.00"), result.totalDiscount());
        assertEquals(new BigDecimal("0.00"), result.totalAmount());
    }

    @Test
    void selectsTheBestDiscountWithoutCombiningCampaignsForOneProduct() {
        OrderPricingResult result = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, "20.00")),
                List.of(
                        discount(1, 1, DiscountType.FIXED, "3.00", null, null),
                        discount(2, 1, DiscountType.PERCENT, "20.00", null, null)));

        assertEquals(new BigDecimal("4.00"), result.totalDiscount());
        assertEquals(Long.valueOf(2), result.items().get(0).campaignId());
    }

    @Test
    void breaksEqualDiscountTiesByLowerCampaignId() {
        OrderPricingResult lowIdFirst = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, "20.00")),
                List.of(
                        discount(3, 1, DiscountType.FIXED, "5.00", null, null),
                        discount(9, 1, DiscountType.FIXED, "5.00", null, null)));
        OrderPricingResult highIdFirst = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, "20.00")),
                List.of(
                        discount(9, 1, DiscountType.FIXED, "5.00", null, null),
                        discount(3, 1, DiscountType.FIXED, "5.00", null, null)));

        assertEquals(new BigDecimal("5.00"), lowIdFirst.totalDiscount());
        assertEquals(Long.valueOf(3), lowIdFirst.items().get(0).campaignId());
        assertEquals(new BigDecimal("5.00"), highIdFirst.totalDiscount());
        assertEquals(Long.valueOf(3), highIdFirst.items().get(0).campaignId());
    }

    @Test
    void calculatesExactTotalsAcrossMultipleItemsAndQuantities() {
        OrderPricingResult result = price(
                List.of(item(1, 2), item(2, 3)),
                Map.of(1L, product(1, "10.00"), 2L, product(2, "5.00")),
                List.of(
                        discount(10, 1, DiscountType.PERCENT, "10.00", null, null),
                        discount(20, 2, DiscountType.FIXED, "2.00", null, null)));

        assertEquals(new BigDecimal("27.00"), result.totalAmount());
        assertEquals(new BigDecimal("8.00"), result.totalDiscount());
        assertEquals(2, result.items().size());
        assertEquals(new BigDecimal("2.00"), result.items().get(0).discountApplied());
        assertEquals(new BigDecimal("6.00"), result.items().get(1).discountApplied());
        assertEquals(Long.valueOf(10), result.items().get(0).campaignId());
        assertEquals(Long.valueOf(20), result.items().get(1).campaignId());
    }

    @Test
    void acceptsAnOrderExactlyAtTheSupportedMaximum() {
        OrderPricingResult result = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, MAX_ORDER_TOTAL.toPlainString())),
                List.of());

        assertEquals(MAX_ORDER_TOTAL, result.totalAmount());
    }

    @Test
    void acceptsADiscountExactlyAtTheSupportedMaximum() {
        OrderPricingResult result = price(
                List.of(item(1, 1)),
                Map.of(1L, product(1, MAX_ORDER_TOTAL.toPlainString())),
                List.of(discount(1, 1, DiscountType.PERCENT, "100.00", null, null)));

        assertEquals(MAX_ORDER_TOTAL, result.totalDiscount());
        assertEquals(new BigDecimal("0.00"), result.totalAmount());
    }

    @Test
    void rejectsOrderTotalsAboveTheSupportedMaximum() {
        assertThrows(BadRequestException.class, () -> price(
                List.of(item(1, 2)),
                Map.of(1L, product(1, MAX_ORDER_TOTAL.toPlainString())),
                List.of()));
    }

    private OrderPricingResult price(
            List<CreateOrderItemRequest> items,
            Map<Long, ProductResponse> products,
            List<ActiveDiscount> discounts) {
        return pricingService.price(items, products, discounts);
    }

    private static CreateOrderItemRequest item(long productId, int quantity) {
        return new CreateOrderItemRequest(productId, quantity);
    }

    private static ProductResponse product(long id, String price) {
        return new ProductResponse(
                id, "SKU-" + id, "Product " + id, null, new BigDecimal(price),
                100, true, null, null, Set.of(), 0, null, null);
    }

    private static ActiveDiscount discount(
            long campaignId,
            long productId,
            DiscountType type,
            String value,
            String customValue,
            String minimum) {
        return new ActiveDiscount(
                campaignId,
                "Campaign " + campaignId,
                productId,
                type,
                new BigDecimal(value),
                customValue == null ? null : new BigDecimal(customValue),
                minimum == null ? null : new BigDecimal(minimum));
    }
}
