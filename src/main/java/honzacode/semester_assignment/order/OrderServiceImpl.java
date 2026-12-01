package honzacode.semester_assignment.order;

import honzacode.semester_assignment.auth.AuthService;
import honzacode.semester_assignment.campaign.CampaignService;
import honzacode.semester_assignment.customer.CustomerService;
import honzacode.semester_assignment.order.dto.CreateOrderRequest;
import honzacode.semester_assignment.order.dto.OrderResponse;
import honzacode.semester_assignment.order.dto.UpdateOrderStatusRequest;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.filter.FieldRegistry;
import honzacode.semester_assignment.shared.filter.FilterField;
import honzacode.semester_assignment.shared.filter.FilterService;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
class OrderServiceImpl implements OrderService {

    private static final FieldRegistry<Order> FILTER_FIELDS = new FieldRegistry<>(Map.of(
            "id", FilterField.number("id", Long.class),
            "customerId", FilterField.number("customerId", Long.class),
            "createdBy", FilterField.number("createdBy", Long.class),
            "status", FilterField.enumeration("status", OrderStatus.class),
            "totalAmount", FilterField.number("totalAmount", java.math.BigDecimal.class),
            "totalDiscount", FilterField.number("totalDiscount", java.math.BigDecimal.class),
            "createdAt", FilterField.date("createdAt", java.time.Instant.class)));

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final AuthService authService;
    private final CustomerService customerService;
    private final ProductService productService;
    private final CampaignService campaignService;
    private final PricingService pricingService;
    private final FilterService filterService;

    OrderServiceImpl(
            OrderRepository orderRepository,
            OrderMapper orderMapper,
            AuthService authService,
            CustomerService customerService,
            ProductService productService,
            CampaignService campaignService,
            PricingService pricingService,
            FilterService filterService) {
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
        this.authService = authService;
        this.customerService = customerService;
        this.productService = productService;
        this.campaignService = campaignService;
        this.pricingService = pricingService;
        this.filterService = filterService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> findAll(Pageable pageable, String filter) {
        Page<OrderResponse> page = orderRepository.findAll(
                filterService.specification(filter, FILTER_FIELDS), pageable).map(orderMapper::toResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return orderRepository.findById(id)
                .map(orderMapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Order " + id + " was not found."));
    }

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest request, String createdByEmail) {
        customerService.findById(request.customerId());
        Long createdBy = authService.findByEmail(createdByEmail).id();
        Map<Long, ProductResponse> products = new HashMap<>();
        Set<Long> productIds = new HashSet<>();

        for (var item : request.items()) {
            if (!productIds.add(item.productId())) {
                throw new BadRequestException("An order can contain each product only once.");
            }
            ProductResponse product = productService.findById(item.productId());
            if (!product.active()) {
                throw new ConflictException("Inactive products cannot be ordered.");
            }
            products.put(item.productId(), product);
        }

        var activeDiscounts = campaignService.findActiveDiscounts(productIds);
        OrderPricingResult pricing = pricingService.price(request.items(), products, activeDiscounts);
        for (PricedOrderItem item : pricing.items().stream()
                .sorted(java.util.Comparator.comparing(PricedOrderItem::productId))
                .toList()) {
            productService.reserveStock(item.productId(), item.quantity());
        }

        Order order = new Order(
                request.customerId(),
                createdBy,
                pricing.totalAmount(),
                pricing.totalDiscount());
        for (PricedOrderItem item : pricing.items()) {
            order.addItem(new OrderItem(
                    item.productId(),
                    item.quantity(),
                    item.unitPrice(),
                    item.discountApplied(),
                    item.campaignId()));
        }
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public OrderResponse updateStatus(Long id, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order " + id + " was not found."));
        if (order.getStatus() != OrderStatus.NEW) {
            throw new ConflictException("Only new orders can change status.");
        }
        if (request.status() == OrderStatus.CANCELLED) {
            order.getItems().stream()
                    .sorted(java.util.Comparator.comparing(OrderItem::getProductId))
                    .forEach(item -> productService.restoreStock(item.getProductId(), item.getQuantity()));
        } else if (request.status() != OrderStatus.PAID) {
            throw new BadRequestException("Order status can only be changed to PAID or CANCELLED.");
        }
        order.setStatus(request.status());
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }
}
