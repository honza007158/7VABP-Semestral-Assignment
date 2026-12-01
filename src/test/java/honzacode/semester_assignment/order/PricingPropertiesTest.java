package honzacode.semester_assignment.order;

import honzacode.semester_assignment.campaign.DiscountType;
import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
import honzacode.semester_assignment.order.dto.CreateOrderItemRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingPropertiesTest {

    private final PercentDiscountStrategy percentStrategy = new PercentDiscountStrategy();
    private final FixedDiscountStrategy fixedStrategy = new FixedDiscountStrategy();

    @Property(tries = 200)
    void discountsStayWithinTheUnitPrice(
            @ForAll("money") BigDecimal price,
            @ForAll("money") BigDecimal fixedValue,
            @ForAll("percentages") BigDecimal percentage) {
        BigDecimal fixedDiscount = fixedStrategy.calculate(price, fixedValue);
        BigDecimal percentDiscount = percentStrategy.calculate(price, percentage);

        assertTrue(fixedDiscount.signum() >= 0);
        assertTrue(fixedDiscount.compareTo(price) <= 0);
        assertTrue(percentDiscount.signum() >= 0);
        assertTrue(percentDiscount.compareTo(price) <= 0);
    }

    @Property(tries = 150)
    void totalsStayNonnegativeAndPricingIsDeterministic(
            @ForAll("money") BigDecimal unitPrice,
            @ForAll("quantities") int quantity,
            @ForAll("percentages") BigDecimal percentage) {
        ProductResponse product = new ProductResponse(
                1L, "PROPERTY-SKU", "Property product", null, unitPrice,
                Integer.MAX_VALUE, true, null, null, Set.of(), 0, null, null);
        List<CreateOrderItemRequest> requestedItems = List.of(new CreateOrderItemRequest(1L, quantity));
        Map<Long, ProductResponse> products = Map.of(1L, product);
        List<ActiveDiscount> discounts = List.of(new ActiveDiscount(
                1L,
                "Property campaign",
                1L,
                DiscountType.PERCENT,
                percentage,
                null,
                null));
        PricingService pricingService = new PricingService(List.of(fixedStrategy, percentStrategy));

        OrderPricingResult first = pricingService.price(requestedItems, products, discounts);
        OrderPricingResult second = pricingService.price(requestedItems, products, discounts);
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));

        assertTrue(first.totalAmount().signum() >= 0);
        assertTrue(first.totalDiscount().signum() >= 0);
        assertTrue(first.totalDiscount().compareTo(subtotal) <= 0);
        assertEquals(first, second);
    }

    @Provide
    Arbitrary<BigDecimal> money() {
        return Arbitraries.bigDecimals()
                .between(new BigDecimal("0.00"), new BigDecimal("100000.00"))
                .ofScale(2);
    }

    @Provide
    Arbitrary<BigDecimal> percentages() {
        return Arbitraries.bigDecimals()
                .between(new BigDecimal("0.00"), new BigDecimal("100.00"))
                .ofScale(2);
    }

    @Provide
    Arbitrary<Integer> quantities() {
        return Arbitraries.integers().between(1, 100);
    }
}
