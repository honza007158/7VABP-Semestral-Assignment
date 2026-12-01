package honzacode.semester_assignment.campaign;

import com.jayway.jsonpath.JsonPath;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.campaign.dto.ActiveDiscount;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    private long productId;

    @BeforeEach
    void createProduct() {
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Campaign category", null, null));
        productId = productService.create(new CreateProductRequest(
                "campaign-test-sku",
                "Campaign product",
                null,
                new BigDecimal("25.00"),
                10,
                category.id())).id();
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
                .andExpect(status().isNoContent());
        perform(delete("/api/v1/campaigns/" + campaignId), "admin", "ADMIN")
                .andExpect(status().isNoContent());
        perform(get("/api/v1/campaigns/" + campaignId), "cashier", "CASHIER")
                .andExpect(status().isNotFound());

        assertTrue(campaignService.findActiveDiscounts(Set.of(productId)).isEmpty());
    }

    @Test
    void rejectsActivationOfExpiredDraftAndCashierCampaignWrites() throws Exception {
        long expiredId = createCampaign("Expired offer", LocalDate.now().minusDays(5), LocalDate.now().minusDays(1));
        perform(post("/api/v1/campaigns/" + expiredId + "/activate"), "manager", "MANAGER")
                .andExpect(status().isConflict());

        perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Cashier attempt", LocalDate.now(),
                                LocalDate.now().plusDays(2), "10.00")),
                "cashier", "CASHIER")
                .andExpect(status().isForbidden());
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
