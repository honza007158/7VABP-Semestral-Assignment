package honzacode.semester_assignment.order;

import com.jayway.jsonpath.JsonPath;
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
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderApiTest {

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
    private JdbcTemplate jdbcTemplate;

    private String suffix;
    private String userEmail;
    private long customerId;
    private long categoryId;
    private long productId;
    private List<Long> productIds;
    private List<Long> campaignIds;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        productIds = new ArrayList<>();
        campaignIds = new ArrayList<>();
        userEmail = "order-" + suffix + "@example.com";
        authService.register(new RegisterRequest(userEmail, "test-password-123"));
        customerId = customerService.create(
                new CreateCustomerRequest("Order", "Customer", "customer-" + suffix + "@example.com")).id();
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Order category " + suffix, null, null));
        categoryId = category.id();
        productId = createProduct("order-product-" + suffix, "Order product", 10).id();
    }

    @AfterEach
    void cleanUpNonTransactionalFixtures() {
        jdbcTemplate.update("""
                DELETE FROM order_items
                WHERE order_id IN (
                    SELECT id FROM orders
                    WHERE created_by = (SELECT id FROM users WHERE email = ?)
                )
                """, userEmail);
        jdbcTemplate.update("""
                DELETE FROM orders
                WHERE created_by = (SELECT id FROM users WHERE email = ?)
                """, userEmail);
        campaignIds.forEach(id -> jdbcTemplate.update("DELETE FROM campaigns WHERE id = ?", id));
        productIds.forEach(id -> jdbcTemplate.update("DELETE FROM products WHERE id = ?", id));
        jdbcTemplate.update("DELETE FROM customers WHERE id = ?", customerId);
        jdbcTemplate.update("DELETE FROM users WHERE email = ?", userEmail);
        jdbcTemplate.update("DELETE FROM categories WHERE id = ?", categoryId);
    }

    @Test
    void createsPricesListsAndTransitionsOrderToPaid() throws Exception {
        var campaign = campaignService.create(new CreateCampaignRequest(
                "Order campaign " + suffix,
                null,
                DiscountType.PERCENT,
                new BigDecimal("20.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                new BigDecimal("50.00")));
        campaignIds.add(campaign.id());
        campaignService.assignProducts(campaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(productId, new BigDecimal("30.00")))));
        campaignService.activate(campaign.id());

        MvcResult created = perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest("""
                                {"productId":%d,"quantity":2}
                                """.formatted(productId))),
                "CASHIER")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.totalAmount").value(35.00))
                .andExpect(jsonPath("$.totalDiscount").value(15.00))
                .andExpect(jsonPath("$.items[0].unitPrice").value(25.00))
                .andExpect(jsonPath("$.items[0].discountApplied").value(15.00))
                .andExpect(jsonPath("$.items[0].campaignId").value(campaign.id()))
                .andReturn();
        long orderId = idFrom(created);
        assertEquals(8, productService.findById(productId).stockQuantity());

        perform(get("/api/v1/orders/" + orderId), "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(35.00))
                .andExpect(jsonPath("$.items[0].lineTotal").value(35.00));
        perform(get("/api/v1/orders")
                        .param("size", "100")
                        .param("sort", "id,desc")
                        .param("filter", "status eq NEW AND totalAmount ge 30"),
                "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) orderId)));

        perform(put("/api/v1/orders/" + orderId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"PAID\"}"),
                "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        perform(put("/api/v1/orders/" + orderId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"CANCELLED\"}"),
                "CASHIER")
                .andExpect(status().isConflict());
        assertEquals(8, productService.findById(productId).stockQuantity());
    }

    @Test
    void skipsCampaignsBelowTheirMinimumAndRestoresStockOnCancellation() throws Exception {
        var campaign = campaignService.create(new CreateCampaignRequest(
                "Minimum campaign " + suffix,
                null,
                DiscountType.PERCENT,
                new BigDecimal("50.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                new BigDecimal("30.00")));
        campaignIds.add(campaign.id());
        campaignService.assignProducts(campaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(productId, null))));
        campaignService.activate(campaign.id());

        MvcResult created = createOrder(productId, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(25.00))
                .andExpect(jsonPath("$.totalDiscount").value(0.00))
                .andReturn();
        long orderId = idFrom(created);
        assertEquals(9, productService.findById(productId).stockQuantity());

        perform(put("/api/v1/orders/" + orderId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"CANCELLED\"}"),
                "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(10, productService.findById(productId).stockQuantity());

        perform(put("/api/v1/orders/" + orderId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"status\":\"CANCELLED\"}"),
                "CASHIER")
                .andExpect(status().isConflict());
    }

    @Test
    void appliesTheBestSingleDiscountAndCapsFixedDiscountAtTheUnitPrice() throws Exception {
        var fixedCampaign = campaignService.create(new CreateCampaignRequest(
                "Fixed campaign " + suffix,
                null,
                DiscountType.FIXED,
                new BigDecimal("100.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                null));
        campaignIds.add(fixedCampaign.id());
        campaignService.assignProducts(fixedCampaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(productId, null))));
        campaignService.activate(fixedCampaign.id());

        var percentCampaign = campaignService.create(new CreateCampaignRequest(
                "Percent campaign " + suffix,
                null,
                DiscountType.PERCENT,
                new BigDecimal("50.00"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(3),
                null));
        campaignIds.add(percentCampaign.id());
        campaignService.assignProducts(percentCampaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(productId, null))));
        campaignService.activate(percentCampaign.id());

        createOrder(productId, 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(0.00))
                .andExpect(jsonPath("$.totalDiscount").value(25.00))
                .andExpect(jsonPath("$.items[0].campaignId").value(fixedCampaign.id()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollsBackEarlierStockReservationsWhenAnyItemCannotBeReserved() throws Exception {
        long secondProductId = createProduct("order-second-" + suffix, "Second product", 1).id();

        perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"items":[
                                  {"productId":%d,"quantity":1},
                                  {"productId":%d,"quantity":2}
                                ]}
                                """.formatted(customerId, productId, secondProductId)),
                "CASHIER")
                .andExpect(status().isConflict());

        assertEquals(10, productService.findById(productId).stockQuantity());
        assertEquals(1, productService.findById(secondProductId).stockQuantity());
    }

    @Test
    void rejectsDuplicateProductsAndCashierRequestsRemainAuthenticated() throws Exception {
        perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"items":[
                                  {"productId":%d,"quantity":1},
                                  {"productId":%d,"quantity":1}
                                ]}
                                """.formatted(customerId, productId, productId)),
                "CASHIER")
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest("""
                                {"productId":%d,"quantity":1}
                                """.formatted(productId))))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions createOrder(long requestedProductId, int quantity) throws Exception {
        return perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest("""
                                {"productId":%d,"quantity":%d}
                                """.formatted(requestedProductId, quantity))),
                "CASHIER");
    }

    private String orderRequest(String item) {
        return """
                {"customerId":%d,"items":[%s]}
                """.formatted(customerId, item);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String role) throws Exception {
        return mockMvc.perform(request.with(
                SecurityMockMvcRequestPostProcessors.user(userEmail).roles(role)));
    }

    private long idFrom(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ProductResponse createProduct(String sku, String name, int stock) {
        ProductResponse product = productService.create(new CreateProductRequest(
                sku, name, null, new BigDecimal("25.00"), stock, categoryId));
        productIds.add(product.id());
        return product;
    }
}
