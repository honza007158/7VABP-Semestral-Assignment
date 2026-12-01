package honzacode.semester_assignment.campaign;

import com.jayway.jsonpath.JsonPath;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
import honzacode.semester_assignment.campaign.dto.AssignProductsRequest;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.campaign.dto.ProductAssignmentRequest;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CampaignApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CampaignService campaignService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long categoryId;
    private long productId;
    private Long atomicCampaignId;
    private Long atomicExtraProductId;
    private Long atomicExtraCategoryId;
    private boolean cleanCommittedFixtures;

    @BeforeEach
    void createProduct() {
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Campaign category", null, null));
        categoryId = category.id();
        productId = productService.create(new CreateProductRequest(
                "campaign-test-sku",
                "Campaign product",
                null,
                new BigDecimal("25.00"),
                10,
                categoryId)).id();
        atomicCampaignId = null;
        atomicExtraProductId = null;
        atomicExtraCategoryId = null;
        cleanCommittedFixtures = false;
    }

    @AfterEach
    void cleanCommittedBatchFixtures() {
        if (!cleanCommittedFixtures) {
            return;
        }
        if (atomicCampaignId != null) {
            jdbcTemplate.update("DELETE FROM campaign_products WHERE campaign_id = ?", atomicCampaignId);
            jdbcTemplate.update("DELETE FROM campaigns WHERE id = ?", atomicCampaignId);
        }
        for (Long id : new Long[]{productId, atomicExtraProductId}) {
            if (id != null) {
                jdbcTemplate.update("DELETE FROM product_tags WHERE product_id = ?", id);
                jdbcTemplate.update("DELETE FROM products WHERE id = ?", id);
            }
        }
        for (Long id : new Long[]{categoryId, atomicExtraCategoryId}) {
            if (id != null) {
                jdbcTemplate.update("DELETE FROM categories WHERE id = ?", id);
            }
        }
    }

    @Test
    void createsAssignsActivatesAndFindsDiscountsForActiveCampaigns() throws Exception {
        long campaignId = createCampaign("Summer offer", LocalDate.now().minusDays(1), LocalDate.now().plusDays(7));

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":12.50}]}
                                """.formatted(productId)),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(1))
                .andExpect(jsonPath("$.products[0].productId").value(productId))
                .andExpect(jsonPath("$.products[0].productSku").value("CAMPAIGN-TEST-SKU"))
                .andExpect(jsonPath("$.products[0].customDiscountValue").value(12.50));

        perform(get("/api/v1/campaigns")
                        .param("productId", String.valueOf(productId))
                        .param("filter", "status in (DRAFT,ACTIVE) AND startDate le " + LocalDate.now())
                        .param("size", "1"),
                "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("DRAFT"));

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":null}]}
                                """.formatted(productId)),
                "manager", "MANAGER")
                .andExpect(status().isConflict());

        perform(post("/api/v1/campaigns/" + campaignId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        perform(get("/api/v1/campaigns/active"), "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        var activeDiscounts = campaignService.findActiveDiscounts(Set.of(productId));
        assertEquals(1, activeDiscounts.size());
        ActiveDiscount discount = activeDiscounts.get(0);
        assertEquals(campaignId, discount.campaignId());
        assertEquals(new BigDecimal("12.50"), discount.customDiscountValue());
        assertTrue(discount.discountValue().compareTo(new BigDecimal("10.00")) == 0);

        perform(put("/api/v1/campaigns/" + campaignId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Updated offer", LocalDate.now().minusDays(1),
                                LocalDate.now().plusDays(7), "10.00")),
                "manager", "MANAGER")
                .andExpect(status().isConflict());
        perform(delete("/api/v1/campaigns/" + campaignId + "/products/" + productId),
                "manager", "MANAGER")
                .andExpect(status().isConflict());
    }

    @Test
    void validatesDiscountRulesProductAssignmentsAndDraftLifecycle() throws Exception {
        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Invalid percentage", LocalDate.now(),
                                LocalDate.now().plusDays(1), "101.00")),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Reversed dates", LocalDate.now().plusDays(1),
                                LocalDate.now(), "10.00")),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Invalid dates", LocalDate.now(),
                                LocalDate.now(), "10.00")),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        long campaignId = createCampaign("Draft offer", LocalDate.now(), LocalDate.now().plusDays(5));

        perform(put("/api/v1/campaigns/" + campaignId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Revised offer", LocalDate.now(),
                                LocalDate.now().plusDays(5), "15.00")),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Revised offer"));

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":999999,"customDiscountValue":null}]}
                                """),
                "manager", "MANAGER")
                .andExpect(status().isNotFound());

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[
                                  {"productId":%d,"customDiscountValue":null},
                                  {"productId":%d,"customDiscountValue":null}
                                ]}
                                """.formatted(productId, productId)),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        perform(delete("/api/v1/campaigns/" + campaignId + "/products/" + productId),
                "manager", "MANAGER")
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        perform(delete("/api/v1/campaigns/" + campaignId), "admin", "ADMIN")
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        perform(get("/api/v1/campaigns/" + campaignId), "cashier", "CASHIER")
                .andExpect(status().isNotFound());

        assertTrue(campaignService.findActiveDiscounts(Set.of(productId)).isEmpty());
    }

    @Test
    void rejectsActivationOfExpiredDraftAndCashierCampaignWrites() throws Exception {
        long expiredId = createCampaign("Expired offer", LocalDate.now().minusDays(5), LocalDate.now().minusDays(1));
        perform(post("/api/v1/campaigns/" + expiredId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isConflict());
        perform(get("/api/v1/campaigns/999999"), "cashier", "CASHIER")
                .andExpect(status().isNotFound());

        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Cashier attempt", LocalDate.now(),
                                LocalDate.now().plusDays(2), "10.00")),
                "cashier", "CASHIER")
                .andExpect(status().isForbidden());
    }

    @Test
    void validatesCampaignValueBoundariesAndTrimsNames() throws Exception {
        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Missing values\"}"),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Zero percentage", LocalDate.now(),
                                LocalDate.now().plusDays(1), "0.00")),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("  Maximum percentage  ", LocalDate.now(),
                                LocalDate.now().plusDays(1), "100.00")),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Maximum percentage"))
                .andExpect(jsonPath("$.discountValue").value(100.00));

        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Minimum fixed","discountType":"FIXED","discountValue":0.01,
                                 "startDate":"%s","endDate":"%s","minOrderAmount":0.00}
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(1))),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.minOrderAmount").value(0.00));
        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Negative minimum","discountType":"FIXED","discountValue":1.00,
                                 "startDate":"%s","endDate":"%s","minOrderAmount":-0.01}
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(1))),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void campaignAssignmentsAreValidatedAndBatchFailureLeavesNoPartialChanges() throws Exception {
        cleanCommittedFixtures = true;
        long campaignId = createCampaign("Atomic offer", LocalDate.now(), LocalDate.now().plusDays(5));
        atomicCampaignId = campaignId;
        long categoryId = categoryService.create(
                new CreateCategoryRequest("Atomic campaign category", null, null)).id();
        atomicExtraCategoryId = categoryId;
        long inactiveProductId = productService.create(new CreateProductRequest(
                "inactive-campaign-product", "Inactive campaign product", null,
                new BigDecimal("10.00"), 5, categoryId)).id();
        atomicExtraProductId = inactiveProductId;
        productService.delete(inactiveProductId);

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"products\":[]}"),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        String oversizedAssignments = java.util.stream.IntStream.range(0, 101)
                .mapToObj(index -> "{\"productId\":" + (1000 + index) + ",\"customDiscountValue\":null}")
                .collect(java.util.stream.Collectors.joining(","));
        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"products\":[" + oversizedAssignments + "]}"),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":null},
                                             {"productId":%d,"customDiscountValue":null}]}
                                """.formatted(productId, inactiveProductId)),
                "manager", "MANAGER")
                .andExpect(status().isConflict());
        perform(get("/api/v1/campaigns/" + campaignId), "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products.length()").value(0));

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":100.00}]}
                                """.formatted(productId)),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].customDiscountValue").value(100.00));
        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":100.01}]}
                                """.formatted(inactiveProductId)),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        perform(delete("/api/v1/campaigns/" + campaignId + "/products/" + inactiveProductId),
                "manager", "MANAGER")
                .andExpect(status().isNotFound());

        perform(post("/api/v1/campaigns/" + campaignId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isOk());
        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":null}]}
                                """.formatted(inactiveProductId)),
                "manager", "MANAGER")
                .andExpect(status().isConflict());
        perform(delete("/api/v1/campaigns/" + campaignId), "admin", "ADMIN")
                .andExpect(status().isConflict());
        perform(get("/api/v1/campaigns").param("productId", "0"), "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptsPositiveFixedCustomDiscountAndRejectsZero() throws Exception {
        MvcResult result = perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Fixed custom","discountType":"FIXED","discountValue":5.00,
                                 "startDate":"%s","endDate":"%s","minOrderAmount":null}
                                """.formatted(LocalDate.now(), LocalDate.now().plusDays(1))),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andReturn();
        long campaignId = ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();

        perform(post("/api/v1/campaigns/" + campaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":2.50}]}
                                """.formatted(productId)),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].customDiscountValue").value(2.50));
        long otherCampaignId = createCampaign("Zero custom", LocalDate.now(), LocalDate.now().plusDays(1));
        perform(post("/api/v1/campaigns/" + otherCampaignId + "/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"products":[{"productId":%d,"customDiscountValue":0.00}]}
                                """.formatted(productId)),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
    }

    @Test
    void activeCampaignDateRangeIncludesBothBoundaryDates() throws Exception {
        LocalDate today = LocalDate.now();
        long startTodayId = createCampaign("Starts today", today, today.plusDays(1));
        long endTodayId = createCampaign("Ends today", today.minusDays(1), today);
        long futureId = createCampaign("Future only", today.plusDays(1), today.plusDays(2));
        campaignService.assignProducts(startTodayId,
                new AssignProductsRequest(java.util.List.of(new ProductAssignmentRequest(productId, null))));
        campaignService.assignProducts(endTodayId,
                new AssignProductsRequest(java.util.List.of(new ProductAssignmentRequest(productId, null))));

        perform(post("/api/v1/campaigns/" + startTodayId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isOk());
        perform(post("/api/v1/campaigns/" + endTodayId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isOk());
        perform(post("/api/v1/campaigns/" + futureId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isOk());

        perform(get("/api/v1/campaigns/active"), "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + startTodayId + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + endTodayId + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + futureId + ")]").isEmpty());
        var activeDiscountCampaignIds = campaignService.findActiveDiscounts(Set.of(productId)).stream()
                .map(ActiveDiscount::campaignId)
                .collect(java.util.stream.Collectors.toSet());
        assertTrue(activeDiscountCampaignIds.contains(startTodayId));
        assertTrue(activeDiscountCampaignIds.contains(endTodayId));
        assertFalse(activeDiscountCampaignIds.contains(futureId));
    }

    @Test
    void combinesProductAssociationFiltersSortingAndPaging() throws Exception {
        var first = campaignService.create(new CreateCampaignRequest(
                "Page offer Alpha", null, DiscountType.PERCENT, new BigDecimal("10.00"),
                LocalDate.now(), LocalDate.now().plusDays(2), null));
        var second = campaignService.create(new CreateCampaignRequest(
                "Page offer Beta", null, DiscountType.FIXED, new BigDecimal("5.00"),
                LocalDate.now(), LocalDate.now().plusDays(2), null));
        for (long campaignId : new long[]{first.id(), second.id()}) {
            campaignService.assignProducts(campaignId, new AssignProductsRequest(
                    java.util.List.of(new ProductAssignmentRequest(productId, null))));
        }

        perform(get("/api/v1/campaigns")
                        .param("productId", String.valueOf(productId))
                        .param("filter", "status eq DRAFT AND startDate le " + LocalDate.now())
                        .param("sort", "name,desc")
                        .param("page", "0")
                        .param("size", "1"),
                "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Page offer Beta"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        perform(get("/api/v1/campaigns")
                        .param("productId", String.valueOf(productId))
                        .param("filter", "name ct 'absent offer'"),
                "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/v1/campaigns").param("filter", "discountType eq unknown"),
                "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/campaigns").param("filter", "startDate ge 'not-a-date'"),
                "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
    }

    private long createCampaign(String name, LocalDate startDate, LocalDate endDate) throws Exception {
        MvcResult result = perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest(name, startDate, endDate, "10.00")),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String username, String role)
            throws Exception {
        return mockMvc.perform(request.with(
                SecurityMockMvcRequestPostProcessors.user(username).roles(role)));
    }

    private String campaignRequest(String name, LocalDate startDate, LocalDate endDate, String discountValue) {
        return """
                {
                  "name":"%s","description":null,"discountType":"PERCENT","discountValue":%s,
                  "startDate":"%s","endDate":"%s","minOrderAmount":50.00
                }
                """.formatted(name, discountValue, startDate, endDate);
    }
}
