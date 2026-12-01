package honzacode.semester_assignment.report;

import honzacode.semester_assignment.auth.AuthService;
import honzacode.semester_assignment.auth.dto.RegisterRequest;
import honzacode.semester_assignment.campaign.CampaignService;
import honzacode.semester_assignment.campaign.DiscountType;
import honzacode.semester_assignment.campaign.dto.AssignProductsRequest;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.ProductAssignmentRequest;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.customer.CustomerService;
import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.order.OrderService;
import honzacode.semester_assignment.order.OrderStatus;
import honzacode.semester_assignment.order.dto.CreateOrderItemRequest;
import honzacode.semester_assignment.order.dto.CreateOrderRequest;
import honzacode.semester_assignment.order.dto.UpdateOrderStatusRequest;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReportApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private CampaignService campaignService;

    @Autowired
    private OrderService orderService;

    private String userEmail;
    private long customerId;
    private long productId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        userEmail = "report-" + suffix + "@example.com";
        authService.register(new RegisterRequest(userEmail, "test-password-123"));
        customerId = customerService.create(
                new CreateCustomerRequest("Report", "Customer", "report-customer-" + suffix + "@example.com")).id();
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Report category " + suffix, null, null));
        productId = productService.create(new CreateProductRequest(
                "report-product-" + suffix,
                "Report product",
                null,
                new BigDecimal("25.00"),
                10,
                category.id())).id();
    }

    @Test
    void aggregatesPaidSalesAndDiscountsAndIncludesCampaignsWithoutSales() throws Exception {
        var noSalesCampaign = campaignService.create(new CreateCampaignRequest(
                "No sales " + userEmail,
                null,
                DiscountType.PERCENT,
                new BigDecimal("10.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                null));

        var salesCampaign = campaignService.create(new CreateCampaignRequest(
                "Sales " + userEmail,
                null,
                DiscountType.PERCENT,
                new BigDecimal("20.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                null));
        campaignService.assignProducts(salesCampaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(productId, null))));
        campaignService.activate(salesCampaign.id());

        var order = orderService.create(
                new CreateOrderRequest(customerId, List.of(new CreateOrderItemRequest(productId, 2))),
                userEmail);
        var cancelledOrder = orderService.create(
                new CreateOrderRequest(customerId, List.of(new CreateOrderItemRequest(productId, 1))),
                userEmail);
        orderService.updateStatus(
                cancelledOrder.id(), new UpdateOrderStatusRequest(OrderStatus.CANCELLED));

        perform(get("/api/v1/reports/campaign-performance"), "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].campaignId").value(noSalesCampaign.id()))
                .andExpect(jsonPath("$[0].itemsSold").value(0))
                .andExpect(jsonPath("$[0].totalDiscountGiven").value(0.00))
                .andExpect(jsonPath("$[1].campaignId").value(salesCampaign.id()))
                .andExpect(jsonPath("$[1].itemsSold").value(0))
                .andExpect(jsonPath("$[1].totalDiscountGiven").value(0.00));

        orderService.updateStatus(order.id(), new UpdateOrderStatusRequest(OrderStatus.PAID));

        perform(get("/api/v1/reports/campaign-performance"), "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].itemsSold").value(0))
                .andExpect(jsonPath("$[0].totalDiscountGiven").value(0.00))
                .andExpect(jsonPath("$[1].itemsSold").value(2))
                .andExpect(jsonPath("$[1].totalDiscountGiven").value(10.00));
    }

    @Test
    void requiresAuthenticationToReadReports() throws Exception {
        mockMvc.perform(get("/api/v1/reports/campaign-performance")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aggregatesPaidQuantitiesAndDiscountsAcrossOrdersInStableCampaignOrder() throws Exception {
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Report multiple category " + UUID.randomUUID(), null, null));
        long secondProductId = productService.create(new CreateProductRequest(
                "report-second-" + UUID.randomUUID(),
                "Second report product",
                null,
                new BigDecimal("25.00"),
                10,
                category.id())).id();
        long zeroDiscountProductId = productService.create(new CreateProductRequest(
                "report-zero-" + UUID.randomUUID(),
                "Zero discount product",
                null,
                new BigDecimal("0.01"),
                2,
                category.id())).id();

        var multiLineCampaign = campaignService.create(new CreateCampaignRequest(
                "Multi-line sales",
                null,
                DiscountType.PERCENT,
                new BigDecimal("20.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(2),
                null));
        campaignService.assignProducts(multiLineCampaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(productId, null),
                new ProductAssignmentRequest(secondProductId, null))));
        campaignService.activate(multiLineCampaign.id());

        var zeroDiscountCampaign = campaignService.create(new CreateCampaignRequest(
                "Rounded zero discount",
                null,
                DiscountType.PERCENT,
                new BigDecimal("1.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(2),
                null));
        campaignService.assignProducts(zeroDiscountCampaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(zeroDiscountProductId, null))));
        campaignService.activate(zeroDiscountCampaign.id());

        var firstOrder = orderService.create(new CreateOrderRequest(customerId, List.of(
                new CreateOrderItemRequest(productId, 2),
                new CreateOrderItemRequest(secondProductId, 1))), userEmail);
        orderService.updateStatus(firstOrder.id(), new UpdateOrderStatusRequest(OrderStatus.PAID));
        var secondOrder = orderService.create(new CreateOrderRequest(customerId, List.of(
                new CreateOrderItemRequest(productId, 3))), userEmail);
        orderService.updateStatus(secondOrder.id(), new UpdateOrderStatusRequest(OrderStatus.PAID));
        var zeroDiscountOrder = orderService.create(new CreateOrderRequest(customerId, List.of(
                new CreateOrderItemRequest(zeroDiscountProductId, 1))), userEmail);
        orderService.updateStatus(zeroDiscountOrder.id(), new UpdateOrderStatusRequest(OrderStatus.PAID));

        perform(get("/api/v1/reports/campaign-performance"), "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].campaignId").value(multiLineCampaign.id()))
                .andExpect(jsonPath("$[0].itemsSold").value(6))
                .andExpect(jsonPath("$[0].totalDiscountGiven").value(30.00))
                .andExpect(jsonPath("$[1].campaignId").value(zeroDiscountCampaign.id()))
                .andExpect(jsonPath("$[1].itemsSold").value(1))
                .andExpect(jsonPath("$[1].totalDiscountGiven").value(0.00));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String role) throws Exception {
        return mockMvc.perform(request.with(
                SecurityMockMvcRequestPostProcessors.user("report-reader").roles(role)));
    }
}
