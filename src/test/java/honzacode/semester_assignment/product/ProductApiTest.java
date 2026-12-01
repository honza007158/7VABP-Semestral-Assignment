package honzacode.semester_assignment.product;

import com.jayway.jsonpath.JsonPath;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
class ProductApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long categoryId;
    private String categoryName;
    private String productSku;
    private boolean cleanCommittedFixtures;

    @BeforeEach
    void createCategory() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        categoryName = "Coffee-" + suffix;
        productSku = "sku-100-" + suffix;
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest(categoryName, null, null));
        categoryId = category.id();
        cleanCommittedFixtures = false;
    }

    @AfterEach
    void cleanCommittedProductFixtures() {
        if (!cleanCommittedFixtures) {
            return;
        }
        jdbcTemplate.update(
                "DELETE FROM product_tags WHERE product_id IN "
                        + "(SELECT id FROM products WHERE category_id = ?)",
                categoryId);
        jdbcTemplate.update("DELETE FROM products WHERE category_id = ?", categoryId);
        jdbcTemplate.update("DELETE FROM categories WHERE id = ?", categoryId);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void createsUpdatesTagsPaginatesAndSoftDeletesProducts() throws Exception {
        cleanCommittedFixtures = true;
        MvcResult created = perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest(productSku, "Coffee", "12.50", 10, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.sku").value(productSku.toUpperCase(Locale.ROOT)))
                .andExpect(jsonPath("$.categoryName").value(categoryName))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        long productId = idFrom(created);

        perform(put("/api/v1/products/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku":"%s","name":"Roasted Coffee","description":"Dark roast",
                                  "price":15.25,"stockQuantity":8,"active":true,"categoryId":%d
                                }
                                """.formatted(productSku.toUpperCase(Locale.ROOT), categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Roasted Coffee"))
                .andExpect(jsonPath("$.price").value(15.25))
                .andExpect(jsonPath("$.version").value(1));

        perform(put("/api/v1/products/" + productId + "/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tags":[" Sale ","SALE","winter"]}
                                """),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags.length()").value(2))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.tags").value(containsInAnyOrder("sale", "winter")));

        perform(get("/api/v1/products")
                        .param("page", "0")
                        .param("size", "101")
                        .param("filter", "(price gt 10 OR tags cv 'SALE')"
                                + " AND name ct 'coffee' AND active eq true"),
                "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").value(1));

        perform(get("/api/v1/products").param("filter", "price ct 'cheap'"), "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/products").param("filter", "price gt 'cheap'"), "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/products").param("filter", "unknownField eq 'x'"), "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/products").param("filter", "name ct '%'"), "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        perform(delete("/api/v1/categories/" + categoryId), "admin", "ADMIN")
                .andExpect(status().isConflict());
        perform(delete("/api/v1/products/" + productId), "admin", "ADMIN")
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        perform(get("/api/v1/products/" + productId), "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        perform(get("/api/v1/products/999999"), "cashier", "CASHIER")
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesProductFieldsAndRejectsDuplicateSkus() throws Exception {
        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"bad","name":"Bad","price":0,"stockQuantity":-1,"categoryId":%d}
                                """.formatted(categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("sku-200", "Coffee", "1.00", 2, 999999)),
                "manager", "MANAGER")
                .andExpect(status().isNotFound());

        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("sku-200", "Coffee", "1.00", 2, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isCreated());

        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("SKU-200", "Duplicate", "1.00", 2, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isConflict());
    }

    @Test
    void reserveStockEnforcesQuantityAvailabilityAndActiveState() {
        ProductResponse created = productService.create(new CreateProductRequest(
                "sku-300", "Coffee", null, new BigDecimal("10.00"), 5, categoryId));

        ProductResponse reserved = productService.reserveStock(created.id(), 3);
        assertEquals(2, reserved.stockQuantity());
        assertEquals(created.version() + 1, reserved.version());

        assertThrows(ConflictException.class, () -> productService.reserveStock(created.id(), 3));
        assertThrows(BadRequestException.class, () -> productService.reserveStock(created.id(), 0));

        productService.delete(created.id());
        assertThrows(ConflictException.class, () -> productService.reserveStock(created.id(), 1));
    }

    @Test
    void filtersTagsAndPagesDistinctProductsWithAccurateTotals() throws Exception {
        ProductResponse lowerPrice = productService.create(new CreateProductRequest(
                "page-product-1", "Page product one", null, new BigDecimal("10.00"), 5, categoryId));
        ProductResponse higherPrice = productService.create(new CreateProductRequest(
                "page-product-2", "Page product two", null, new BigDecimal("20.00"), 5, categoryId));
        for (ProductResponse product : new ProductResponse[]{lowerPrice, higherPrice}) {
            perform(put("/api/v1/products/" + product.id() + "/tags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tags\":[\"featured\",\"limited\"]}"),
                    "manager", "MANAGER")
                    .andExpect(status().isOk());
        }

        perform(get("/api/v1/products")
                        .param("filter", "active eq true AND tags cv 'FEATURED'")
                        .param("sort", "price,desc")
                        .param("page", "0")
                        .param("size", "1"),
                "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(higherPrice.id()))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        perform(get("/api/v1/products").param("filter", "name ct 'no matching product'"),
                "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/v1/products").param("filter", "active eq 'yes'"),
                "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
        perform(get("/api/v1/products").param("filter", "stockQuantity eq 2147483648"),
                "cashier", "CASHIER")
                .andExpect(status().isBadRequest());
    }

    @Test
    void validatesProductUpdatesAndTagReplacementBoundaries() throws Exception {
        ProductResponse first = productService.create(new CreateProductRequest(
                "update-sku-1", "First product", null, new BigDecimal("10.00"), 5, categoryId));
        ProductResponse second = productService.create(new CreateProductRequest(
                "update-sku-2", "Second product", null, new BigDecimal("20.00"), 5, categoryId));

        perform(put("/api/v1/products/" + first.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":" UPDATE-SKU-1 ","name":"  Updated first  ","price":11.25,
                                 "stockQuantity":5,"active":true,"categoryId":%d}
                                """.formatted(categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("UPDATE-SKU-1"))
                .andExpect(jsonPath("$.name").value("Updated first"));

        perform(put("/api/v1/products/" + first.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"update-sku-2","name":"Duplicate SKU","price":11.25,
                                 "stockQuantity":5,"active":true,"categoryId":%d}
                                """.formatted(categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isConflict());
        perform(put("/api/v1/products/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"unknown","name":"Unknown","price":11.25,
                                 "stockQuantity":5,"active":true,"categoryId":%d}
                                """.formatted(categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isNotFound());
        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("sku-precision", "Precision", "1.001", 0, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("sku-minimum", "Minimum", "0.01", 0, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(0.01))
                .andExpect(jsonPath("$.stockQuantity").value(0));
        perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("sku-" + "x".repeat(65), "Long SKU", "1.00", 0, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());

        perform(put("/api/v1/products/" + first.id() + "/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\":[\" \"]}"),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        perform(put("/api/v1/products/" + first.id() + "/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\":[\"" + "x".repeat(65) + "\"]}"),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        String oversizedTags = java.util.stream.IntStream.range(0, 51)
                .mapToObj(index -> "\"tag-" + index + "\"")
                .collect(java.util.stream.Collectors.joining(","));
        perform(put("/api/v1/products/" + first.id() + "/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\":[" + oversizedTags + "]}"),
                "manager", "MANAGER")
                .andExpect(status().isBadRequest());
        perform(put("/api/v1/products/" + first.id() + "/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\":[]}"),
                "manager", "MANAGER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags.length()").value(0));
        assertEquals("UPDATE-SKU-2", second.sku());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String username, String role)
            throws Exception {
        return mockMvc.perform(request.with(
                SecurityMockMvcRequestPostProcessors.user(username).roles(role)));
    }

    private long idFrom(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String productRequest(String sku, String name, String price, int stock, long category) {
        return """
                {"sku":"%s","name":"%s","description":null,"price":%s,"stockQuantity":%d,"categoryId":%d}
                """.formatted(sku, name, price, stock, category);
    }
}
