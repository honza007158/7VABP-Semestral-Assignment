package honzacode.semester_assignment.mariadb;

import honzacode.semester_assignment.auth.AuthService;
import honzacode.semester_assignment.auth.dto.RegisterRequest;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.customer.CustomerService;
import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.order.OrderService;
import honzacode.semester_assignment.order.dto.CreateOrderItemRequest;
import honzacode.semester_assignment.order.dto.CreateOrderRequest;
import honzacode.semester_assignment.product.Product;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.shared.exception.ConflictException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest
class ConcurrentStockIT {

    @Container
    private static final MariaDBContainer<?> MARIA_DB = new MariaDBContainer<>("mariadb:11.4")
            .withDatabaseName("semester_assignment_concurrency_it")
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
    private AuthService authService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private ProductService productService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @Timeout(60)
    void competingReservationsForFinalUnitHaveExactlyOneWinner() throws Exception {
        var product = createProduct(1);

        List<Boolean> results = runTogether(
                () -> reserveIfAvailable(product.id()),
                () -> reserveIfAvailable(product.id()));

        assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
        assertEquals(0, productService.findById(product.id()).stockQuantity());
    }

    @Test
    @Timeout(60)
    void competingOrdersForFinalUnitPersistOnlyOneOrder() throws Exception {
        var product = createProduct(1);
        String suffix = UUID.randomUUID().toString();
        String email = "concurrent-" + suffix + "@example.com";
        authService.register(new RegisterRequest(email, "concurrent-test-password-1"));
        long customerId = customerService.create(
                new CreateCustomerRequest("Concurrent", "Customer", "concurrent-" + suffix + "@example.com")).id();
        var request = new CreateOrderRequest(customerId, List.of(
                new CreateOrderItemRequest(product.id(), 1)));

        List<Boolean> results = runTogether(
                () -> createOrderIfAvailable(request, email),
                () -> createOrderIfAvailable(request, email));

        assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
        assertEquals(0, productService.findById(product.id()).stockQuantity());
        assertEquals(1, count("""
                SELECT COUNT(*) FROM orders
                WHERE created_by = (SELECT id FROM users WHERE email = ?)
                """, email));
        assertEquals(1, count("SELECT COUNT(*) FROM order_items WHERE product_id = ?", product.id()));
    }

    @Test
    @Timeout(60)
    void staleOptimisticProductUpdateCannotOverwriteNewerVersion() throws Exception {
        var product = createProduct(2);
        CountDownLatch loaded = new CountDownLatch(2);

        List<Boolean> results = runTogether(
                () -> updateProductFromSameVersion(product.id(), "Concurrent name one", loaded),
                () -> updateProductFromSameVersion(product.id(), "Concurrent name two", loaded));

        assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
        assertEquals(1, results.stream().filter(result -> !result).count());
        var updated = productService.findById(product.id());
        assertTrue(List.of("Concurrent name one", "Concurrent name two").contains(updated.name()));
        assertEquals(1, updated.version());
    }

    private ProductResponse createProduct(int stock) {
        String suffix = UUID.randomUUID().toString();
        CategoryResponse category = categoryService.create(
                new CreateCategoryRequest("Concurrency category " + suffix, null, null));
        return productService.create(new CreateProductRequest(
                "concurrency-" + suffix, "Concurrency product", null,
                new BigDecimal("10.00"), stock, category.id()));
    }

    private boolean reserveIfAvailable(Long productId) {
        try {
            productService.reserveStock(productId, 1);
            return true;
        } catch (ConflictException | OptimisticLockingFailureException conflict) {
            return false;
        }
    }

    private boolean createOrderIfAvailable(CreateOrderRequest request, String email) {
        try {
            orderService.create(request, email);
            return true;
        } catch (ConflictException | OptimisticLockingFailureException conflict) {
            return false;
        }
    }

    private boolean updateProductFromSameVersion(
            Long productId,
            String name,
            CountDownLatch loaded) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        try {
            transaction.executeWithoutResult(status -> {
                Product product = entityManager.find(Product.class, productId);
                loaded.countDown();
                await(loaded);
                product.setName(name);
                entityManager.flush();
            });
            return true;
        } catch (OptimisticLockException | OptimisticLockingFailureException conflict) {
            return false;
        }
    }

    private <T> List<T> runTogether(Callable<T> first, Callable<T> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<T> firstResult = executor.submit(synchronizedTask(first, ready, start));
            Future<T> secondResult = executor.submit(synchronizedTask(second, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS), "Both workers should be ready");
            start.countDown();
            return List.of(firstResult.get(30, TimeUnit.SECONDS), secondResult.get(30, TimeUnit.SECONDS));
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Workers should stop");
        }
    }

    private <T> Callable<T> synchronizedTask(
            Callable<T> task,
            CountDownLatch ready,
            CountDownLatch start) {
        return () -> {
            ready.countDown();
            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent test start timed out.");
            }
            return task.call();
        };
    }

    private void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent transaction barrier timed out.");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent test was interrupted.", exception);
        }
    }

    private int count(String query, Object... args) {
        return jdbcTemplate.queryForObject(query, Integer.class, args);
    }
}
