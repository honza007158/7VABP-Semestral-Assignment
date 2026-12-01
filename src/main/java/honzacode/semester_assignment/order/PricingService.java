package honzacode.semester_assignment.order;

import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
import honzacode.semester_assignment.campaign.DiscountType;
import honzacode.semester_assignment.order.dto.CreateOrderItemRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
class PricingService {

    private static final BigDecimal MAX_ORDER_TOTAL = new BigDecimal("9999999999.99");

    private final Map<DiscountType, DiscountStrategy> strategies;

    PricingService(List<DiscountStrategy> strategies) {
        this.strategies = strategies.stream()
                .collect(Collectors.toUnmodifiableMap(DiscountStrategy::type, strategy -> strategy));
    }

    OrderPricingResult price(
            List<CreateOrderItemRequest> requestedItems,
            Map<Long, ProductResponse> products,
            List<ActiveDiscount> activeDiscounts) {
        BigDecimal subtotal = requestedItems.stream()
                .map(item -> products.get(item.productId()).price()
                        .multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PricedOrderItem> pricedItems = new ArrayList<>(requestedItems.size());
        BigDecimal totalDiscount = BigDecimal.ZERO;
        for (CreateOrderItemRequest requestedItem : requestedItems) {
            ProductResponse product = products.get(requestedItem.productId());
            ActiveDiscount bestDiscount = findBestDiscount(
                    product, activeDiscounts, subtotal, requestedItem.productId());
            BigDecimal unitDiscount = bestDiscount == null
                    ? BigDecimal.ZERO.setScale(2)
                    : strategy(bestDiscount).calculate(product.price(), discountValue(bestDiscount));
            BigDecimal lineDiscount = unitDiscount.multiply(BigDecimal.valueOf(requestedItem.quantity()));
            totalDiscount = totalDiscount.add(lineDiscount);
            pricedItems.add(new PricedOrderItem(
                    requestedItem.productId(),
                    requestedItem.quantity(),
                    product.price(),
                    lineDiscount,
                    bestDiscount == null ? null : bestDiscount.campaignId()));
        }
        BigDecimal totalAmount = subtotal.subtract(totalDiscount);
        if (totalAmount.compareTo(MAX_ORDER_TOTAL) > 0 || totalDiscount.compareTo(MAX_ORDER_TOTAL) > 0) {
            throw new BadRequestException("Order totals exceed the supported monetary range.");
        }
        return new OrderPricingResult(totalAmount, totalDiscount, List.copyOf(pricedItems));
    }

    private ActiveDiscount findBestDiscount(
            ProductResponse product,
            List<ActiveDiscount> activeDiscounts,
            BigDecimal subtotal,
            Long productId) {
        ActiveDiscount best = null;
        BigDecimal bestValue = BigDecimal.ZERO;
        for (ActiveDiscount candidate : activeDiscounts) {
            if (!candidate.productId().equals(productId)
                    || (candidate.minOrderAmount() != null && subtotal.compareTo(candidate.minOrderAmount()) < 0)) {
                continue;
            }
            BigDecimal candidateValue = strategy(candidate).calculate(product.price(), discountValue(candidate));
            if (candidateValue.compareTo(bestValue) > 0
                    || (candidateValue.compareTo(bestValue) == 0
                    && (best == null || candidate.campaignId().compareTo(best.campaignId()) < 0))) {
                best = candidate;
                bestValue = candidateValue;
            }
        }
        return best;
    }

    private DiscountStrategy strategy(ActiveDiscount discount) {
        return strategies.get(discount.discountType());
    }

    private BigDecimal discountValue(ActiveDiscount discount) {
        return discount.customDiscountValue() == null
                ? discount.discountValue()
                : discount.customDiscountValue();
    }
}
