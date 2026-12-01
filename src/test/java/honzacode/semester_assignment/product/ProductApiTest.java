package honzacode.semester_assignment.product;

import com.jayway.jsonpath.JsonPath;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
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
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
class ProductApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    private long categoryId;

    @BeforeEach
    void createCategory() {
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Coffee", null, null));
        categoryId = category.id();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void createsUpdatesTagsPaginatesAndSoftDeletesProducts() throws Exception {
        MvcResult created = perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest("sku-100", "Coffee", "12.50", 10, categoryId)),
                "manager", "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.sku").value("SKU-100"))
                .andExpect(jsonPath("$.categoryName").value("Coffee"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        long productId = idFrom(created);

        perform(put("/api/v1/products/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku":"SKU-100","name":"Roasted Coffee","description":"Dark roast",
                                  "price":15.25,"stockQuantity":8,"active":true,"categoryId":%d
                                }
                                """.formatted(categoryId)),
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
                .andExpect(status().isNoContent());
        perform(get("/api/v1/products/" + productId), "cashier", "CASHIER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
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
