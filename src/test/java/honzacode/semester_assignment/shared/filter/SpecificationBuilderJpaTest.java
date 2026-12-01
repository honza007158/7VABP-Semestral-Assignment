package honzacode.semester_assignment.shared.filter;

import honzacode.semester_assignment.campaign.Campaign;
import honzacode.semester_assignment.campaign.CampaignStatus;
import honzacode.semester_assignment.campaign.DiscountType;
import honzacode.semester_assignment.category.Category;
import honzacode.semester_assignment.customer.Customer;
import honzacode.semester_assignment.product.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:specification-builder;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class SpecificationBuilderJpaTest {

    private static final long ROOT_CATEGORY_ID = 1001L;
    private static final long COFFEE_CATEGORY_ID = 1002L;
    private static final long TEA_CATEGORY_ID = 1003L;
    private static final long FIRST_PRODUCT_ID = 1101L;
    private static final long SECOND_PRODUCT_ID = 1102L;
    private static final long THIRD_PRODUCT_ID = 1103L;

    private static final FieldRegistry<Product> PRODUCT_FIELDS = new FieldRegistry<>(Map.of(
            "id", FilterField.number("id", Long.class),
            "sku", FilterField.text("sku"),
            "name", FilterField.text("name"),
            "description", FilterField.text("description"),
            "price", FilterField.number("price", BigDecimal.class),
            "stockQuantity", FilterField.number("stockQuantity", Integer.class),
            "active", FilterField.bool("active"),
            "category.name", FilterField.text("category.name"),
            "tags", FilterField.stringCollection("tags")));
    private static final FieldRegistry<Customer> CUSTOMER_FIELDS = new FieldRegistry<>(Map.of(
            "loyaltyPoints", FilterField.number("loyaltyPoints", Long.class),
            "registeredAt", FilterField.date("registeredAt", Instant.class)));
    private static final FieldRegistry<Campaign> CAMPAIGN_FIELDS = new FieldRegistry<>(Map.of(
            "discountType", FilterField.enumeration("discountType", DiscountType.class),
            "status", FilterField.enumeration("status", CampaignStatus.class),
            "discountValue", FilterField.number("discountValue", BigDecimal.class),
            "startDate", FilterField.date("startDate", LocalDate.class)));

    @Autowired
    private EntityManager entityManager;

    private FilterService filterService;

    @BeforeEach
    void insertDeterministicFixtures() {
        filterService = new FilterService(new FilterParser(new FilterTokenizer()), new SpecificationBuilder());

        execute("""
                INSERT INTO categories (id, name, description, parent_id)
                VALUES (1001, 'Coffee', 'Coffee category', NULL),
                       (1002, 'Ground Coffee', 'Ground beans', 1001),
                       (1003, 'Tea', 'Tea category', NULL)
                """);
        execute("""
                INSERT INTO products
                    (id, sku, name, description, price, stock_quantity, active, category_id, version,
                     created_at, updated_at)
                VALUES
                    (1101, 'BEAN-1', 'Coffee beans', 'Fresh 100% Origin_A back\\slash', 10.00, 3, TRUE, 1002, 0,
                     TIMESTAMP '2026-01-01 00:00:00', TIMESTAMP '2026-01-01 00:00:00'),
                    (1102, 'BEAN-2', 'Coffee grinder', 'Fresh 100X OriginXA backXslash', 20.00, 6, FALSE, 1002, 0,
                     TIMESTAMP '2026-01-02 00:00:00', TIMESTAMP '2026-01-02 00:00:00'),
                    (1103, 'TEA-1', 'Green tea', 'Loose leaf tea', 30.00, 9, TRUE, 1003, 0,
                     TIMESTAMP '2026-01-03 00:00:00', TIMESTAMP '2026-01-03 00:00:00')
                """);
        execute("""
                INSERT INTO product_tags (product_id, tag)
                VALUES (1101, 'specialty'), (1101, 'single-origin'), (1102, 'sale'), (1103, 'organic')
                """);
        execute("""
                INSERT INTO customers (id, first_name, last_name, email, loyalty_points, registered_at)
                VALUES
                    (1201, 'Ada', 'Lovelace', 'ada@example.test', 8,
                     TIMESTAMP '2026-01-01 10:00:00'),
                    (1202, 'Grace', 'Hopper', 'grace@example.test', 12,
                     TIMESTAMP '2026-01-02 10:00:00')
                """);
        execute("""
                INSERT INTO campaigns
                    (id, name, description, discount_type, discount_value, start_date, end_date, status,
                     min_order_amount, created_at, updated_at)
                VALUES
                    (1301, 'Percent offer', NULL, 'PERCENT', 10.00, DATE '2026-01-01', DATE '2026-02-01',
                     'DRAFT', NULL, TIMESTAMP '2026-01-01 00:00:00', TIMESTAMP '2026-01-01 00:00:00'),
                    (1302, 'Fixed offer', NULL, 'FIXED', 20.00, DATE '2026-01-02', DATE '2026-02-02',
                     'ACTIVE', NULL, TIMESTAMP '2026-01-02 00:00:00', TIMESTAMP '2026-01-02 00:00:00')
                """);
        entityManager.flush();
    }

    @Test
    void appliesCompatibleOperatorsAndTextEscapingToRealProductQueries() {
        assertProductIds("price eq 20", SECOND_PRODUCT_ID);
        assertProductIds("active ne true", SECOND_PRODUCT_ID);
        assertProductIds("price gt 20", THIRD_PRODUCT_ID);
        assertProductIds("price ge 20", SECOND_PRODUCT_ID, THIRD_PRODUCT_ID);
        assertProductIds("price lt 20", FIRST_PRODUCT_ID);
        assertProductIds("price le 20", FIRST_PRODUCT_ID, SECOND_PRODUCT_ID);
        assertProductIds("price in (10, 30)", FIRST_PRODUCT_ID, THIRD_PRODUCT_ID);
        assertProductIds("name in ('COFFEE BEANS', 'GREEN TEA')", FIRST_PRODUCT_ID, THIRD_PRODUCT_ID);
        assertProductIds("name eq 'COFFEE BEANS'", FIRST_PRODUCT_ID);
        assertProductIds("name ne 'coffee beans'", SECOND_PRODUCT_ID, THIRD_PRODUCT_ID);
        assertProductIds("name ct 'COFFEE'", FIRST_PRODUCT_ID, SECOND_PRODUCT_ID);
        assertProductIds("sku sw 'bean'", FIRST_PRODUCT_ID, SECOND_PRODUCT_ID);
        assertProductIds("tags cv 'SPECIALTY'", FIRST_PRODUCT_ID);
        assertProductIds("stockQuantity ge 6", SECOND_PRODUCT_ID, THIRD_PRODUCT_ID);
        assertProductIds("category.name eq 'ground coffee'", FIRST_PRODUCT_ID, SECOND_PRODUCT_ID);

        assertProductIds("description ct '100%'", FIRST_PRODUCT_ID);
        assertProductIds("description ct 'origin_A'", FIRST_PRODUCT_ID);
        assertProductIds("description ct 'back\\\\slash'", FIRST_PRODUCT_ID);
    }

    @Test
    void supportsOtherRegisteredTypesAndBooleanDateEnumQueries() {
        assertEquals(List.of(1202L), matchingIds(Customer.class, CUSTOMER_FIELDS, "loyaltyPoints gt 10"));
        assertEquals(List.of(1201L), matchingIds(
                Customer.class, CUSTOMER_FIELDS, "registeredAt lt '2026-01-02T00:00:00Z'"));
        assertEquals(List.of(1301L), matchingIds(Campaign.class, CAMPAIGN_FIELDS, "discountType eq percent"));
        assertEquals(List.of(1302L), matchingIds(Campaign.class, CAMPAIGN_FIELDS, "status eq ACTIVE"));
        assertEquals(List.of(1302L), matchingIds(Campaign.class, CAMPAIGN_FIELDS, "startDate ge '2026-01-02'"));
        assertProductIds("active eq true", FIRST_PRODUCT_ID, THIRD_PRODUCT_ID);
    }

    @Test
    void followsAndOrPrecedenceAndParenthesizedGroups() {
        assertProductIds("price eq 10 OR price eq 20 AND active eq false",
                FIRST_PRODUCT_ID, SECOND_PRODUCT_ID);
        assertProductIds("price eq 10 OR price eq 20 AND active eq true", FIRST_PRODUCT_ID);
        assertProductIds("(price eq 10 OR price eq 20) AND active eq false", SECOND_PRODUCT_ID);
    }

    @Test
    void rejectsUnsupportedFieldsOperatorsAndLiteralConversions() {
        assertInvalidProductFilter("unknown eq 1");
        assertInvalidProductFilter("price ct 'cheap'");
        assertInvalidProductFilter("active gt true");
        assertInvalidProductFilter("stockQuantity eq 2147483648");
        assertInvalidProductFilter("active eq 'true'");
        assertInvalidProductFilter("price eq '10'");
        assertInvalidProductFilter("price eq true");
        assertInvalidProductFilter("category.name eq 100");
        assertThrows(InvalidFilterException.class, () -> matchingIds(
                Campaign.class, CAMPAIGN_FIELDS, "startDate eq 'not-a-date'"));
        assertThrows(InvalidFilterException.class, () -> matchingIds(
                Customer.class, CUSTOMER_FIELDS, "registeredAt eq 'not-an-instant'"));
        assertThrows(InvalidFilterException.class, () -> matchingIds(
                Campaign.class, CAMPAIGN_FIELDS, "status eq missing"));
    }

    private void assertInvalidProductFilter(String expression) {
        assertThrows(InvalidFilterException.class, () -> matchingIds(Product.class, PRODUCT_FIELDS, expression),
                expression);
    }

    private void assertProductIds(String expression, Long... expected) {
        assertEquals(List.of(expected), matchingIds(Product.class, PRODUCT_FIELDS, expression), expression);
    }

    private <T> List<Long> matchingIds(Class<T> entityType, FieldRegistry<T> registry, String expression) {
        Specification<T> specification = filterService.specification(expression, registry);
        var criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = criteriaBuilder.createQuery(entityType);
        Root<T> root = query.from(entityType);
        query.select(root)
                .where(specification.toPredicate(root, query, criteriaBuilder))
                .orderBy(criteriaBuilder.asc(root.get("id")));
        return entityManager.createQuery(query).getResultList().stream()
                .map(entity -> ((Number) entityManager.getEntityManagerFactory()
                        .getPersistenceUnitUtil().getIdentifier(entity)).longValue())
                .toList();
    }

    private void execute(String sql) {
        entityManager.createNativeQuery(sql).executeUpdate();
    }
}
