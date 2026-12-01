package honzacode.semester_assignment.auth;

import com.jayway.jsonpath.JsonPath;
import honzacode.semester_assignment.campaign.CampaignService;
import honzacode.semester_assignment.campaign.DiscountType;
import honzacode.semester_assignment.campaign.dto.CreateCampaignRequest;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.customer.CustomerService;
import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.auth.dto.RegisterRequest;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private ProductService productService;

    @Autowired
    private CampaignService campaignService;

    @Test
    void registersCashierAndIssuesBearerTokenForProtectedEndpoints() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"  Cashier@example.com  ","password":"correct-horse-battery"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("cashier@example.com"))
                .andExpect(jsonPath("$.role").value("CASHIER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"another@example.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("The request is invalid."))
                .andExpect(jsonPath("$.instance").value("/api/v1/auth/register"))
                .andExpect(jsonPath("$.errors.password").exists());
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"CASHIER@example.com","password":"correct-horse-battery"}
                                """))
                .andExpect(status().isConflict());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"CASHIER@example.com","password":"correct-horse-battery"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();
        String token = JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(get("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "bearer " + token))
                .andExpect(status().isOk());
        int signatureStart = token.lastIndexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'a' ? 'b' : 'a';
        String tamperedToken = token.substring(0, signatureStart)
                + replacement + token.substring(signatureStart + 1);
        mockMvc.perform(get("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());

        MvcResult openApiResult = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.tags[0]").value("Authentication"))
                .andExpect(jsonPath("$.paths['/api/v1/categories'].get.tags[0]").value("Categories"))
                .andExpect(jsonPath("$.paths['/api/v1/customers'].get.tags[0]").value("Customers"))
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.tags[0]").value("Products"))
                .andExpect(jsonPath("$.paths['/api/v1/campaigns'].get.tags[0]").value("Campaigns"))
                .andExpect(jsonPath("$.paths['/api/v1/orders'].get.tags[0]").value("Orders"))
                .andExpect(jsonPath("$.paths['/api/v1/reports/campaign-performance'].get.tags[0]")
                        .value("Reports"))
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.summary")
                        .value("List products with pagination and optional filtering."))
                .andExpect(jsonPath("$.paths['/api/v1/orders'].post.summary")
                        .value("Create an order and reserve stock."))
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.responses['201'].description")
                        .value("Product created."))
                .andExpect(jsonPath("$.paths['/api/v1/products'].post.responses['409'].description")
                        .value("The SKU is already in use."))
                .andExpect(jsonPath("$.paths['/api/v1/reports/campaign-performance'].get.responses['401']")
                        .exists())
                .andExpect(jsonPath("$.components.schemas.CreateProductRequest.properties.sku.example")
                        .value("SKU-123"))
                .andReturn();
        String openApi = openApiResult.getResponse().getContentAsString();
        Map<String, Object> globalSecurity = JsonPath.read(openApi, "$.security[0]");
        assertTrue(globalSecurity.containsKey("bearerAuth"), "Protected operations inherit bearerAuth.");
        List<String> filterDescriptions = JsonPath.read(openApi,
                "$.paths['/api/v1/products'].get.parameters[?(@.name == 'filter')].description");
        assertTrue(filterDescriptions.stream().anyMatch(description -> description.contains("eq/ne/gt/ge")));
        List<String> filterExamples = JsonPath.read(openApi,
                "$.paths['/api/v1/products'].get.parameters[?(@.name == 'filter')].example");
        assertTrue(filterExamples.contains("(price gt 100 OR tags cv 'sale') AND name ct 'shirt'"));
        List<Map<String, Object>> loginSecurity = JsonPath.read(openApi,
                "$.paths['/api/v1/auth/login'].post.security");
        List<Map<String, Object>> registerSecurity = JsonPath.read(openApi,
                "$.paths['/api/v1/auth/register'].post.security");
        assertTrue(loginSecurity.isEmpty(), "Login must not inherit the global bearer requirement.");
        assertTrue(registerSecurity.isEmpty(), "Registration must not inherit the global bearer requirement.");
        assertEquals("http", JsonPath.read(openApi, "$.components.securitySchemes.bearerAuth.type"));

        MvcResult swaggerUi = mockMvc.perform(get("/swagger-ui.html")).andReturn();
        int swaggerStatus = swaggerUi.getResponse().getStatus();
        if (swaggerStatus >= 300 && swaggerStatus < 400) {
            String redirect = swaggerUi.getResponse().getRedirectedUrl();
            assertTrue(redirect != null && redirect.contains("/swagger-ui/index.html"),
                    "Swagger UI should redirect to its index.");
            mockMvc.perform(get(redirect)).andExpect(status().is2xxSuccessful());
        } else {
            assertTrue(swaggerStatus >= 200 && swaggerStatus < 300,
                    "Swagger UI endpoint should resolve or redirect to its index.");
        }

        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Unauthorized write","description":null,"parentId":null}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.detail").value("You do not have permission to access this resource."))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories"));
    }

    @Test
    void rejectsUnauthenticatedRequestsInvalidTokensAndInvalidCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.instance").value("/api/v1/categories"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("The request is invalid."))
                .andExpect(jsonPath("$.instance").value("/api/v1/auth/login"));

        mockMvc.perform(get("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Basic not-a-jwt"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"unknown@example.com","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password."));
    }

    @Test
    void enforcesPasswordLengthAndUtf8ByteLimit() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"short-password@example.com","password":"too-short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"byte-limit@example.com\",\"password\":\""
                                + "é".repeat(36) + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"byte-overflow@example.com\",\"password\":\""
                                + "é".repeat(37) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Password must not exceed 72 UTF-8 bytes."));
    }

    @Test
    void enforcesRoleMatrixAcrossWritesOrdersReportsAndReads() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String username = "matrix-" + suffix + "@example.com";
        authService.register(new RegisterRequest(username, "matrix-password-123"));
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Matrix category " + suffix, null, null));
        long customerId = customerService.create(
                new CreateCustomerRequest("Matrix", "Customer", "matrix-" + suffix + "@customer.example.com")).id();
        long productId = productService.create(new CreateProductRequest(
                "matrix-" + suffix, "Matrix product", null, new BigDecimal("10.00"), 100, category.id())).id();
        long disposableProductId = productService.create(new CreateProductRequest(
                "matrix-delete-" + suffix, "Disposable product", null,
                new BigDecimal("10.00"), 1, category.id())).id();
        long categoryToDelete = categoryService.create(
                new CreateCategoryRequest("Matrix delete " + suffix, null, null)).id();
        var campaign = campaignService.create(new CreateCampaignRequest(
                "Matrix delete " + suffix, null, DiscountType.PERCENT, new BigDecimal("10.00"),
                LocalDate.now(), LocalDate.now().plusDays(1), null));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Unauthenticated " + suffix + "\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/categories/" + categoryToDelete))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/products/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productUpdate(productId, category.id())))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/products/" + disposableProductId))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(campaignRequest("Unauthenticated " + suffix)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/campaigns/" + campaign.id()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest(customerId, productId)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/reports/campaign-performance"))
                .andExpect(status().isUnauthorized());

        for (String role : List.of("CASHIER", "MANAGER", "ADMIN")) {
            int managerWriteStatus = role.equals("CASHIER") ? 403 : 201;
            int administratorStatus = role.equals("ADMIN") ? 204 : 403;
            int updateStatus = role.equals("CASHIER") ? 403 : 200;

            performAsRole(post("/api/v1/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Matrix " + role + " " + suffix + "\"}"),
                    username, role)
                    .andExpect(status().is(managerWriteStatus));
            performAsRole(put("/api/v1/products/" + productId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(productUpdate(productId, category.id())),
                    username, role)
                    .andExpect(status().is(updateStatus));
            performAsRole(post("/api/v1/campaigns")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(campaignRequest("Matrix " + role + " " + suffix)),
                    username, role)
                    .andExpect(status().is(managerWriteStatus));
            performAsRole(delete("/api/v1/categories/" + categoryToDelete), username, role)
                    .andExpect(status().is(administratorStatus));
            performAsRole(delete("/api/v1/products/" + disposableProductId), username, role)
                    .andExpect(status().is(administratorStatus));
            performAsRole(delete("/api/v1/campaigns/" + campaign.id()), username, role)
                    .andExpect(status().is(administratorStatus));
            performAsRole(get("/api/v1/categories"), username, role)
                    .andExpect(status().isOk());
            performAsRole(get("/api/v1/reports/campaign-performance"), username, role)
                    .andExpect(status().isOk());

            MvcResult createdOrder = performAsRole(post("/api/v1/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(orderRequest(customerId, productId)),
                    username, role)
                    .andExpect(status().isCreated())
                    .andReturn();
            long orderId = ((Number) JsonPath.read(
                    createdOrder.getResponse().getContentAsString(), "$.id")).longValue();
            performAsRole(put("/api/v1/orders/" + orderId + "/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"PAID\"}"),
                    username, role)
                    .andExpect(status().isOk());
        }
    }

    private ResultActions performAsRole(
            MockHttpServletRequestBuilder request,
            String username,
            String role) throws Exception {
        return mockMvc.perform(request.with(
                SecurityMockMvcRequestPostProcessors.user(username).roles(role)));
    }

    private String productUpdate(long productId, long categoryId) {
        return """
                {"sku":"matrix-%s","name":"Matrix product","price":10.00,"stockQuantity":100,
                 "active":true,"categoryId":%d}
                """.formatted(productId, categoryId);
    }

    private String campaignRequest(String name) {
        return """
                {"name":"%s","discountType":"PERCENT","discountValue":10.00,
                 "startDate":"%s","endDate":"%s"}
                """.formatted(name, LocalDate.now(), LocalDate.now().plusDays(1));
    }

    private String orderRequest(long customerId, long productId) {
        return """
                {"customerId":%d,"items":[{"productId":%d,"quantity":1}]}
                """.formatted(customerId, productId);
    }
}
