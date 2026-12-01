package honzacode.semester_assignment.mariadb;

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
import honzacode.semester_assignment.product.dto.ReplaceProductTagsRequest;
import honzacode.semester_assignment.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@SpringBootTest
class MariaDbPersistenceIT {

    @Container
    private static final MariaDBContainer<?> MARIA_DB = new MariaDBContainer<>("mariadb:11.4")
            .withDatabaseName("semester_assignment_it")
            .withUsername("it_user")
            .withPassword("it_password");

    @DynamicPropertySource
    static void configureMariaDb(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MARIA_DB::getJdbcUrl);
        registry.add("spring.datasource.username", MARIA_DB::getUsername);
        registry.add("spring.datasource.password", MARIA_DB::getPassword);
        registry.add("spring.datasource.driver-class-name", MARIA_DB::getDriverClassName);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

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

    @Autowired
    private OrderService orderService;

    @Test
    void appliesAllMigrationsAndCreatesExpectedIndexesAndForeignKeys() {
        List<String> appliedVersions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank",
                String.class);
        assertEquals(6, appliedVersions.size());
        assertEquals("6", appliedVersions.get(appliedVersions.size() - 1));

        for (String table : List.of(
                "categories", "customers", "users", "products", "product_tags",
                "campaigns", "campaign_products", "orders", "order_items")) {
            assertEquals(1, count("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = DATABASE() AND table_name = ?
                    """, table), "Expected migrated table " + table);
        }

        assertEquals(1, count("""
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = 'products'
                  AND index_name = 'idx_products_category_id'
                """));
        assertEquals(1, count("""
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = 'products'
                  AND column_name = 'sku' AND non_unique = 0
                """));
        assertTrue(count("""
                SELECT COUNT(*) FROM information_schema.key_column_usage
                WHERE table_schema = DATABASE() AND table_name = 'products'
                  AND referenced_table_name = 'categories'
                """) > 0);
    }

    @Test
    void roundTripsAggregateEnumsDecimalsTagsAndOrderSnapshots() {
        String suffix = UUID.randomUUID().toString();
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("MariaDB category " + suffix, null, null));
        long customerId = customerService.create(
                new CreateCustomerRequest("Maria", "Customer", "mariadb-" + suffix + "@example.com")).id();
        var user = authService.register(new RegisterRequest("mariadb-user-" + suffix + "@example.com",
                "mariadb-test-password-1"));
        var product = productService.create(new CreateProductRequest(
                "mariadb-" + suffix, "MariaDB product", null,
                new BigDecimal("12.34"), 8, category.id()));
        productService.replaceTags(product.id(), new ReplaceProductTagsRequest(Set.of("Coffee", "sale")));

        var campaign = campaignService.create(new CreateCampaignRequest(
                "MariaDB campaign " + suffix,
                null,
                DiscountType.FIXED,
                new BigDecimal("5.00"),
                LocalDate.now(),
                LocalDate.now().plusDays(1),
                null));
        campaignService.assignProducts(campaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(product.id(), new BigDecimal("2.50")))));
        campaignService.activate(campaign.id());

        var order = orderService.create(new CreateOrderRequest(customerId, List.of(
                new CreateOrderItemRequest(product.id(), 2))), user.email());

        assertTrue(category.id() > 0);
        assertTrue(customerId > 0);
        assertTrue(product.id() > 0);
        assertEquals(new BigDecimal("12.34"), jdbcTemplate.queryForObject(
                "SELECT price FROM products WHERE id = ?", BigDecimal.class, product.id()));
        assertEquals(2, count("SELECT COUNT(*) FROM product_tags WHERE product_id = ?", product.id()));
        assertEquals("FIXED", jdbcTemplate.queryForObject(
                "SELECT discount_type FROM campaigns WHERE id = ?", String.class, campaign.id()));
        assertEquals("ACTIVE", jdbcTemplate.queryForObject(
                "SELECT status FROM campaigns WHERE id = ?", String.class, campaign.id()));
        assertEquals(new BigDecimal("2.50"), jdbcTemplate.queryForObject("""
                SELECT custom_discount_value FROM campaign_products
                WHERE campaign_id = ? AND product_id = ?
                """, BigDecimal.class, campaign.id(), product.id()));
        assertEquals("NEW", jdbcTemplate.queryForObject(
                "SELECT status FROM orders WHERE id = ?", String.class, order.id()));
        assertEquals(new BigDecimal("12.34"), jdbcTemplate.queryForObject(
                "SELECT unit_price FROM order_items WHERE order_id = ?", BigDecimal.class, order.id()));
        assertEquals(new BigDecimal("5.00"), jdbcTemplate.queryForObject(
                "SELECT discount_applied FROM order_items WHERE order_id = ?", BigDecimal.class, order.id()));
        assertEquals(campaign.id(), jdbcTemplate.queryForObject(
                "SELECT campaign_id FROM order_items WHERE order_id = ?", Long.class, order.id()));

        orderService.updateStatus(order.id(), new UpdateOrderStatusRequest(OrderStatus.PAID));
        assertEquals("PAID", jdbcTemplate.queryForObject(
                "SELECT status FROM orders WHERE id = ?", String.class, order.id()));
    }

    @Test
    void enforcesDatabaseUniqueForeignKeyAndCheckConstraints() {
        String suffix = UUID.randomUUID().toString();
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Constraint category " + suffix, null, null));
        var product = productService.create(new CreateProductRequest(
                "constraint-" + suffix, "Constraint product", null,
                new BigDecimal("1.00"), 1, category.id()));
        String insertProduct = """
                INSERT INTO products
                    (sku, name, price, stock_quantity, active, category_id, version, created_at, updated_at)
                VALUES (?, 'Constraint probe', 1.00, ?, TRUE, ?, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
                """;

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(insertProduct, product.sku(), 1, category.id()));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(insertProduct, "missing-category-" + suffix, 1, Long.MAX_VALUE));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(insertProduct, "negative-stock-" + suffix, -1, category.id()));

        var campaign = campaignService.create(new CreateCampaignRequest(
                "Constraint campaign " + suffix,
                null,
                DiscountType.FIXED,
                new BigDecimal("1.00"),
                LocalDate.now(),
                LocalDate.now().plusDays(1),
                null));
        campaignService.assignProducts(campaign.id(), new AssignProductsRequest(List.of(
                new ProductAssignmentRequest(product.id(), null))));
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                INSERT INTO campaign_products (campaign_id, product_id, custom_discount_value)
                VALUES (?, ?, NULL)
                """, campaign.id(), product.id()));
    }

    @Test
    void failedOrderRollsBackEarlierStockReservationsAndOrderRows() {
        String suffix = UUID.randomUUID().toString();
        String creatorEmail = "rollback-" + suffix + "@example.com";
        authService.register(new RegisterRequest(creatorEmail, "rollback-test-password-1"));
        long customerId = customerService.create(new CreateCustomerRequest(
                "Rollback", "Customer", "rollback-customer-" + suffix + "@example.com")).id();
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Rollback category " + suffix, null, null));
        var firstProduct = productService.create(new CreateProductRequest(
                "rollback-first-" + suffix, "First rollback product", null,
                new BigDecimal("10.00"), 5, category.id()));
        var secondProduct = productService.create(new CreateProductRequest(
                "rollback-second-" + suffix, "Second rollback product", null,
                new BigDecimal("10.00"), 1, category.id()));

        assertThrows(ConflictException.class, () -> orderService.create(
                new CreateOrderRequest(customerId, List.of(
                        new CreateOrderItemRequest(firstProduct.id(), 2),
                        new CreateOrderItemRequest(secondProduct.id(), 2))),
                creatorEmail));

        assertEquals(5, productService.findById(firstProduct.id()).stockQuantity());
        assertEquals(1, productService.findById(secondProduct.id()).stockQuantity());
        assertEquals(0, count("""
                SELECT COUNT(*) FROM orders
                WHERE created_by = (SELECT id FROM users WHERE email = ?)
                """, creatorEmail));
        assertEquals(0, count("""
                SELECT COUNT(*) FROM order_items WHERE product_id IN (?, ?)
                """, firstProduct.id(), secondProduct.id()));
    }

    private int count(String query, Object... args) {
        return jdbcTemplate.queryForObject(query, Integer.class, args);
    }
}
