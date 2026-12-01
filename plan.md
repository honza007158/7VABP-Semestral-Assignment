# Retail Store & Promotional Campaign API — Project Plan

Backend REST API in **Java Spring Boot**, organized as **vertical slices** (feature packages) that are **n-layered internally**.

---

## 1. Goals and requirements

### Must have
- REST API with correct HTTP methods: `POST` create, `PUT` update, `DELETE` delete.
- Relational database with **at least 4 tables** and **at least one M:N relationship**.
- API directly or indirectly touches **every table**.
- **JWT** authentication on applicable endpoints.
- Correct HTTP status codes (200, 404, 405, 401/403) and validation of invalid or incomplete payloads.
- **At least one paginated** endpoint.
- **Swagger UI** documentation.
- N-layer architecture and SOLID principles.

### Could have
- Advanced filtering: operators `eq ne gt ge lt le in ct sw cv`, combined with `AND` / `OR` and parentheses (e.g. `(age gt 60 OR age lt 10) AND status eq Active`).

### Delivery and grading
- Demo live or via Teams, then submit a **public Git repository** link.
- Up to 50 points: 25 for clean code and structure, 25 for functionality and architecture.
- Evaluated on quantity (scope) and quality (design, code quality).

---

## 2. Tech stack

| Concern | Choice |
|---|---|
| Language / framework | Java 21, Spring Boot 3.x |
| Persistence | Spring Data JPA (Hibernate), **MariaDB 11.x** (InnoDB, `utf8mb4`); **H2** (in-memory, MariaDB mode) for JUnit integration tests |
| Migrations | Flyway (versioned SQL, seed data) |
| Security | Spring Security 6 + JWT (`jjwt` or Spring OAuth2 resource server) |
| Validation | Jakarta Bean Validation |
| API docs | `springdoc-openapi-starter-webmvc-ui` |
| Mapping | MapStruct |
| Boilerplate | Lombok (sparingly, not on entities with relations) |
| Architecture tests | ArchUnit |
| Tests | **JUnit 5**, Mockito, MockMvc, `@SpringBootTest` + H2 |
| Build | **Maven** (single module, Maven Wrapper `./mvnw` committed to the repo) |
| Local infra | Docker Compose (MariaDB) |

### 2.1 Maven setup

Generate the project at start.spring.io with: **Maven**, **Java 21**, **Jar** packaging, and the dependencies *Spring Web, Spring Data JPA, Validation, Spring Security, MariaDB Driver, H2 Database, Flyway Migration, Lombok*. Add the rest by hand. Check Initializr / Maven Central for current versions rather than copying the ones below.

**Single module.** The vertical slices are packages, not Maven modules; splitting into modules would add complexity with no benefit here.

**`pom.xml` skeleton**

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.x</version> <!-- latest 3.x from Initializr -->
    <relativePath/>
</parent>

<properties>
    <java.version>21</java.version>
    <mapstruct.version>1.6.x</mapstruct.version>
    <springdoc.version>2.8.x</springdoc.version>   <!-- 2.x line is for Spring Boot 3 -->
    <jjwt.version>0.12.x</jjwt.version>
    <archunit.version>1.4.x</archunit.version>
    <lombok-mapstruct-binding.version>0.2.0</lombok-mapstruct-binding.version>
</properties>

<dependencies>
    <!-- core -->
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
    <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-core</artifactId></dependency>
    <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-mysql</artifactId></dependency> <!-- also covers MariaDB -->
    <dependency><groupId>org.mariadb.jdbc</groupId><artifactId>mariadb-java-client</artifactId><scope>runtime</scope></dependency>

    <!-- docs -->
    <dependency><groupId>org.springdoc</groupId><artifactId>springdoc-openapi-starter-webmvc-ui</artifactId><version>${springdoc.version}</version></dependency>

    <!-- JWT (jjwt) -->
    <dependency><groupId>io.jsonwebtoken</groupId><artifactId>jjwt-api</artifactId><version>${jjwt.version}</version></dependency>
    <dependency><groupId>io.jsonwebtoken</groupId><artifactId>jjwt-impl</artifactId><version>${jjwt.version}</version><scope>runtime</scope></dependency>
    <dependency><groupId>io.jsonwebtoken</groupId><artifactId>jjwt-jackson</artifactId><version>${jjwt.version}</version><scope>runtime</scope></dependency>

    <!-- mapping / boilerplate -->
    <dependency><groupId>org.mapstruct</groupId><artifactId>mapstruct</artifactId><version>${mapstruct.version}</version></dependency>
    <dependency><groupId>org.projectlombok</groupId><artifactId>lombok</artifactId><optional>true</optional></dependency>

    <!-- tests (JUnit 5 is included in spring-boot-starter-test) -->
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>com.h2database</groupId><artifactId>h2</artifactId><scope>test</scope></dependency>
    <dependency><groupId>com.tngtech.archunit</groupId><artifactId>archunit-junit5</artifactId><version>${archunit.version}</version><scope>test</scope></dependency>
</dependencies>
```

Spring Boot's parent POM manages versions for everything under `org.springframework.*`, Flyway, the MariaDB driver, H2, JUnit 5, and Lombok, so those need no `<version>`. springdoc, jjwt, MapStruct and ArchUnit are not managed, so they carry explicit versions.

**Annotation processors: the classic Maven pitfall.** Lombok and MapStruct must be configured together, in this order, or MapStruct mappers will silently miss Lombok-generated getters/setters:

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <configuration>
                <annotationProcessorPaths>
                    <path>
                        <groupId>org.projectlombok</groupId>
                        <artifactId>lombok</artifactId>
                        <version>${lombok.version}</version> <!-- managed by the Boot parent -->
                    </path>
                    <path>
                        <groupId>org.projectlombok</groupId>
                        <artifactId>lombok-mapstruct-binding</artifactId>
                        <version>${lombok-mapstruct-binding.version}</version>
                    </path>
                    <path>
                        <groupId>org.mapstruct</groupId>
                        <artifactId>mapstruct-processor</artifactId>
                        <version>${mapstruct.version}</version>
                    </path>
                </annotationProcessorPaths>
                <compilerArgs>
                    <arg>-parameters</arg>
                    <arg>-Amapstruct.defaultComponentModel=spring</arg>
                </compilerArgs>
            </configuration>
        </plugin>

        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
            <configuration>
                <excludes>
                    <exclude>
                        <groupId>org.projectlombok</groupId>
                        <artifactId>lombok</artifactId>
                    </exclude>
                </excludes>
            </configuration>
        </plugin>
    </plugins>
</build>
```

**Unit vs. integration tests.** All tests run via JUnit 5 with zero Docker dependency required during test execution:

- `*Test` classes (unit tests with JUnit 5 + Mockito, `@WebMvcTest`, `@DataJpaTest`, and ArchUnit) run in the `test` phase via Maven Surefire (`./mvnw test`).
- `*IT` classes (`@SpringBootTest` + MockMvc backed by an in-memory H2 database configured in MariaDB compatibility mode) can also run in Surefire or in the `verify` phase via Failsafe:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-failsafe-plugin</artifactId>
    <executions>
        <execution>
            <goals>
                <goal>integration-test</goal>
                <goal>verify</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

**Everyday commands**

| Command | Purpose |
|---|---|
| `./mvnw spring-boot:run` | Run the app locally against MariaDB (start the DB first: `docker compose up -d`) |
| `./mvnw test` | Run all JUnit 5 unit, web-layer, and ArchUnit tests (fast, no Docker needed) |
| `./mvnw verify` | Run all tests including `*IT` JUnit integration tests |
| `./mvnw clean package -DskipTests` | Build the runnable jar in `target/` |
| `./mvnw dependency:tree` | Debug dependency conflicts |

**Config files**

- `src/main/resources/application.yml`: MariaDB datasource and JWT settings read from environment variables with local defaults (e.g. `${JWT_SECRET:dev-only-change-me}`), plus `spring.flyway.enabled=true` and `spring.jpa.hibernate.ddl-auto=validate` (Flyway owns the schema, Hibernate only checks it).

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:mariadb://localhost:3306/retail}
    username: ${DB_USER:retail}
    password: ${DB_PASSWORD:retail}
    driver-class-name: org.mariadb.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true
```

Hibernate 6 detects MariaDB from the JDBC URL, so no explicit dialect is needed.

- `src/test/resources/application-test.yml`: Configures an in-memory H2 database in MariaDB compatibility mode (`MODE=MariaDB`) for JUnit `@SpringBootTest` and `@DataJpaTest` suites so tests run cleanly without external containers.

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:retail_test;MODE=MariaDB;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE
    username: sa
    password:
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: true
```

**`docker-compose.yml`**

```yaml
services:
  db:
    image: mariadb:11
    environment:
      MARIADB_DATABASE: retail
      MARIADB_USER: retail
      MARIADB_PASSWORD: retail
      MARIADB_ROOT_PASSWORD: root
    command: --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
    ports:
      - "3306:3306"
    volumes:
      - db-data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "healthcheck.sh", "--connect", "--innodb_initialized"]
      interval: 10s
      timeout: 5s
      retries: 5

volumes:
  db-data:
```
- Flyway migrations in `src/main/resources/db/migration/`.
- Commit `.mvn/` and `mvnw` / `mvnw.cmd` so reviewers can build without installing Maven.

---

## 3. Domain and database model

### 3.1 Tables (9)

| # | Table | Columns |
|---|---|---|
| 1 | `users` | `id`, `email` (unique), `password_hash`, `role` (ADMIN / MANAGER / CASHIER), `enabled`, `created_at` |
| 2 | `categories` | `id`, `name` (unique), `description`, `parent_id` (optional self-reference) |
| 3 | `products` | `id`, `sku` (unique), `name`, `description`, `price`, `stock_quantity`, `active`, `category_id` (FK), `version`, `created_at`, `updated_at` |
| 4 | `product_tags` | `product_id` (FK), `tag` — `@ElementCollection`, enables the `cv` operator |
| 5 | `campaigns` | `id`, `name`, `description`, `discount_type` (PERCENT / FIXED), `discount_value`, `start_date`, `end_date`, `status` (DRAFT / ACTIVE / ENDED), `min_order_amount` (nullable) |
| 6 | `campaign_products` | **M:N join** — `campaign_id`, `product_id`, `custom_discount_value` (nullable); composite key |
| 7 | `customers` | `id`, `first_name`, `last_name`, `email` (unique), `loyalty_points`, `registered_at` |
| 8 | `orders` | `id`, `customer_id` (FK), `created_by` (FK users), `status` (NEW / PAID / CANCELLED), `total_amount`, `total_discount`, `created_at` |
| 9 | `order_items` | `id`, `order_id` (FK), `product_id` (FK), `quantity`, `unit_price` (snapshot), `discount_applied` (snapshot), `campaign_id` (nullable snapshot) |

### 3.2 Relationships

- Category 1:N Product
- Product **M:N** Campaign (through `campaign_products`, modeled as a join entity because it carries an extra column)
- Customer 1:N Order
- Order 1:N OrderItem
- OrderItem N:1 Product
- User 1:N Order

### 3.3 ER diagram (Mermaid, renders on GitHub)

```mermaid
erDiagram
    CATEGORY ||--o{ PRODUCT : contains
    PRODUCT ||--o{ PRODUCT_TAG : has
    PRODUCT ||--o{ CAMPAIGN_PRODUCT : "in"
    CAMPAIGN ||--o{ CAMPAIGN_PRODUCT : includes
    CUSTOMER ||--o{ ORDERS : places
    USERS ||--o{ ORDERS : creates
    ORDERS ||--o{ ORDER_ITEM : contains
    PRODUCT ||--o{ ORDER_ITEM : "sold as"
```

### 3.4 Design notes

- **Snapshot** `unit_price`, `discount_applied`, `campaign_id` on order items so later price changes never rewrite history.
- Indexes: `products(sku)`, `products(category_id)`, `campaigns(start_date, end_date)`, `orders(customer_id, created_at)`.
- Optimistic locking (`@Version`) on `products` to prevent overselling under concurrency.
- Use `BigDecimal` for all money, never `double`; map to `DECIMAL(12,2)`.

### 3.5 MariaDB-specific notes

- **Engine and charset:** InnoDB (required for foreign keys and transactions) and `utf8mb4` everywhere. Set it in the Compose command and, to be explicit, in each `CREATE TABLE` (`ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`).
- **Primary keys:** `BIGINT NOT NULL AUTO_INCREMENT`; map with `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- **Enums:** store as `VARCHAR` with `@Enumerated(EnumType.STRING)` (avoid MariaDB `ENUM` columns, since adding a value needs a migration).
- **Dates:** `DATE` for campaign start/end, `DATETIME(6)` for timestamps (`created_at`, `updated_at`); map to `LocalDate` / `Instant` or `LocalDateTime`.
- **Booleans:** `BOOLEAN` (alias of `TINYINT(1)`), which Hibernate maps normally.
- **Naming:** lowercase `snake_case` for tables and columns. On Linux, MariaDB table names are case-sensitive, so a mismatch between local Windows/WSL and a Linux server can break things.
- **Case sensitivity in filters:** the default `utf8mb4_unicode_ci` collation is case-insensitive, so `ct` and `sw` are case-insensitive automatically. Keep an explicit `lower()` in the Specification anyway so behavior does not depend on the collation.
- **Locking:** `@Version` optimistic locking works unchanged. A pessimistic write lock becomes `SELECT ... FOR UPDATE` in InnoDB.
- **Index length:** with `utf8mb4`, keep indexed `VARCHAR` columns reasonably short (e.g. `sku` 64, `email` 255) to stay within index key limits.

---

## 4. Architecture: vertical slices, n-layered inside

The assignment asks for n-layer architecture, so each feature slice contains its own layers (controller, service, repository). State this explicitly in the README.

### 4.1 Package structure

```
com.yourname.retail
├── shared/
│   ├── config/        OpenApiConfig, JacksonConfig
│   ├── security/      JwtService, JwtAuthFilter, SecurityConfig,
│   │                  RestAuthenticationEntryPoint, RestAccessDeniedHandler
│   ├── web/           PageResponse<T>, GlobalExceptionHandler, ApiError
│   ├── exception/     NotFoundException, ConflictException, ...
│   └── filter/        Tokenizer, Parser, AST, SpecificationBuilder, FieldRegistry
│
├── auth/              login/register, User entity, roles
├── category/
├── customer/
├── product/           includes tags
├── campaign/          includes the M:N join entity (CampaignProduct)
├── order/             OrderItem, pricing, discount strategies, use cases
└── report/            read-only aggregates
```

### 4.2 Inside every slice

```
product/
├── ProductController.java          public, REST
├── ProductService.java             public interface — the slice's contract
├── ProductServiceImpl.java         package-private
├── ProductRepository.java          package-private
├── Product.java                    entity, public (other slices' entities reference it)
├── ProductMapper.java              package-private, MapStruct
├── ProductFilterFields.java        this slice's FieldRegistry for the filter DSL
└── dto/
    ├── CreateProductRequest.java   records
    ├── UpdateProductRequest.java
    └── ProductResponse.java
```

Package-private visibility makes slice boundaries real: nothing outside `product` can touch `ProductRepository` or `ProductServiceImpl`.

### 4.3 Rules between slices

1. A slice may call another slice **only through its public service interface** (and DTOs), never its repository or implementation.
2. Dependencies must be **acyclic**. Direction:
   `auth`, `category`, `customer` ← `product` ← `campaign` ← `order` ← `report`
3. JPA relations across slices are the one pragmatic exception (`Product` has a `@ManyToOne Category`; `CampaignProduct` references `Product`). Behavior still goes through service interfaces.
4. `shared` holds only cross-cutting infrastructure, never business logic. If something is used by two slices, it belongs in one of them.
5. Controllers never use repositories. Controllers never return entities.

### 4.4 Cross-slice flows

- **Assign product to campaign:** `CampaignServiceImpl` validates product IDs via `ProductService`, then saves `CampaignProduct` through its own repository.
- **Create order:** `OrderServiceImpl` calls `CustomerService`, `ProductService` (load products, `reserveStock(productId, qty)` so the product slice owns its own invariants), and `CampaignService.findActiveDiscounts(productIds)` (returns a small `ActiveDiscount` DTO, not entities), then prices the order with its own `PricingService`.
- **Reports:** use other slices' service interfaces, or its own read-only queries for aggregates. Never writes.
- **Filter DSL:** generic parser and Specification builder in `shared/filter`; each slice registers its own field whitelist.

### 4.5 Cycle trap

`GET /products/{id}/campaigns` would make `product` depend on `campaign` while `campaign` already depends on `product`. Expose it from the campaign slice instead: `GET /campaigns?productId=42`.

### 4.6 Optional: use-case classes in `order`

```
order/
├── OrderController.java
├── OrderService.java            thin facade
├── usecase/
│   ├── CreateOrderUseCase.java
│   ├── CancelOrderUseCase.java
│   └── ChangeOrderStatusUseCase.java
├── pricing/
│   ├── PricingService.java
│   ├── DiscountStrategy.java
│   ├── PercentDiscountStrategy.java
│   └── FixedDiscountStrategy.java
└── ...
```

Keeps `OrderServiceImpl` small and demonstrates SRP clearly.

### 4.7 SOLID mapping (for the demo)

| Principle | Where |
|---|---|
| **S**ingle responsibility | Controller = HTTP, service = business rules, repository = data, parser = its own module, use-case classes in `order` |
| **O**pen/closed | `DiscountStrategy` implementations; per-slice filter field registries |
| **L**iskov | Strategies and service implementations are interchangeable behind their interfaces |
| **I**nterface segregation | Small per-slice service interfaces, no god `StoreService` |
| **D**ependency inversion | Constructor injection of interfaces everywhere; slices depend on each other's interfaces |

### 4.8 Enforce with ArchUnit

```java
@AnalyzeClasses(packages = "com.yourname.retail")
class ArchitectureTest {

    @ArchTest
    static final ArchRule slices_are_free_of_cycles =
        slices().matching("com.yourname.retail.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule controllers_do_not_use_repositories =
        noClasses().that().haveSimpleNameEndingWith("Controller")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository");

    @ArchTest
    static final ArchRule services_do_not_depend_on_controllers =
        noClasses().that().haveSimpleNameEndingWith("ServiceImpl")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Controller");

    // Repeat per slice, or write a custom condition:
    @ArchTest
    static final ArchRule other_slices_do_not_use_product_repository =
        noClasses().that().resideOutsideOfPackage("..product..")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("ProductRepository");
}
```

Alternative: Spring Modulith (`ApplicationModules.of(App.class).verify()`). ArchUnit is simpler to explain.

---

## 5. API design

Base path `/api/v1`. All endpoints require a JWT except `/auth/**` and Swagger.

### 5.1 Auth (`auth` slice)

| Method | Path | Notes |
|---|---|---|
| POST | `/auth/register` | Creates a user (or ADMIN-only user creation) |
| POST | `/auth/login` | Returns `{ accessToken, expiresIn }` |

### 5.2 Categories (`category` slice)

`GET /categories`, `GET /categories/{id}`, `POST /categories`, `PUT /categories/{id}`, `DELETE /categories/{id}` (409 if it still has products).

### 5.3 Products (`product` slice)

| Method | Path | Notes |
|---|---|---|
| GET | `/products` | **Paginated + filter + sort:** `?page=0&size=20&sort=price,desc&filter=...` |
| GET | `/products/{id}` | 404 if missing |
| POST | `/products` | MANAGER/ADMIN; 201 + `Location` header |
| PUT | `/products/{id}` | Full update |
| DELETE | `/products/{id}` | 204; soft-delete (`active=false`) if referenced by orders |
| PUT | `/products/{id}/tags` | Replace tags |

### 5.4 Campaigns (`campaign` slice)

| Method | Path | Notes |
|---|---|---|
| GET | `/campaigns` | Paginated + filter; optional `?productId=` (the product→campaigns view) |
| GET | `/campaigns/{id}` | Includes assigned products |
| POST / PUT / DELETE | `/campaigns[/{id}]` | MANAGER/ADMIN |
| POST | `/campaigns/{id}/products` | Body: product IDs (+ optional custom discount) — writes the M:N |
| DELETE | `/campaigns/{id}/products/{productId}` | Removes one link |
| POST | `/campaigns/{id}/activate` | DRAFT → ACTIVE |
| GET | `/campaigns/active` | Currently running campaigns |

### 5.5 Customers (`customer` slice)

`GET /customers` (paginated + filter), `GET /customers/{id}`, `POST /customers`, `PUT /customers/{id}`, `DELETE /customers/{id}`.

### 5.6 Orders (`order` slice)

| Method | Path | Notes |
|---|---|---|
| POST | `/orders` | Body: `customerId` + items (`productId`, `quantity`); applies pricing, decrements stock |
| GET | `/orders` | Paginated + filter |
| GET | `/orders/{id}` | With items |
| PUT | `/orders/{id}/status` | NEW → PAID, or → CANCELLED (restores stock) |
| POST | `/orders/preview` | Optional: price without saving |

### 5.7 Reports (`report` slice, optional)

`GET /reports/campaign-performance` — per campaign: items sold, total discount given.

### 5.8 Table coverage

| Table | Reached via |
|---|---|
| users | `/auth/*`, `created_by` on orders |
| categories | `/categories`, products |
| products | `/products` |
| product_tags | `/products/{id}/tags`, `cv` filter |
| campaigns | `/campaigns` |
| campaign_products | `/campaigns/{id}/products` |
| customers | `/customers` |
| orders | `/orders` |
| order_items | `/orders` (items in payload and response) |

---

## 6. Business logic

### 6.1 Pricing (`order/pricing`)

1. For each item, find active campaigns (status ACTIVE, today between start and end) containing the product.
2. Compute the discount per campaign via `DiscountStrategy`, using `custom_discount_value` when set.
3. Apply the **best single discount** (stacking is a possible extension).
4. Check `min_order_amount` against the order subtotal if set.
5. Snapshot `unit_price`, `discount_applied`, `campaign_id` on each order item.

### 6.2 Order rules (single `@Transactional` method)

- Reject if stock is insufficient (409 or 422); reject inactive products.
- Decrement stock on create; restore on cancel.
- Optionally award loyalty points (e.g. 1 per 100 CZK).
- Prevent overselling with `@Version` optimistic locking on `Product` (or a pessimistic write lock on the stock read).

### 6.3 Campaign rules

- `end_date` after `start_date`; percent discount between 0 and 100.
- Only DRAFT campaigns can be edited freely.
- Optional `@Scheduled` job flips campaigns to ENDED after `end_date`.

---

## 7. Security (JWT)

- `SecurityFilterChain`: stateless sessions, CSRF disabled, permit `/api/v1/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**`; everything else authenticated.
- `JwtAuthFilter` (`OncePerRequestFilter`): reads `Authorization: Bearer ...`, validates signature and expiry, sets the `SecurityContext`.
- Passwords hashed with `BCryptPasswordEncoder`.
- JWT secret from an environment variable, never committed.
- Method security with `@PreAuthorize`:
  - GET endpoints: any authenticated user
  - product / campaign / category writes: MANAGER, ADMIN
  - deletes and user management: ADMIN
  - create orders: CASHIER, MANAGER, ADMIN
- `RestAuthenticationEntryPoint` (401) and `RestAccessDeniedHandler` (403) return JSON. Exceptions thrown inside security filters never reach `@RestControllerAdvice`.
- Swagger: define a `bearerAuth` security scheme so the **Authorize** button works.
- Seed three users (admin, manager, cashier) and document the credentials in the README.

---

## 8. Validation and error handling

**Validation:** Bean Validation annotations on request DTOs (`@NotBlank`, `@NotNull`, `@Positive`, `@Size`, `@Email`, `@DecimalMin`), `@Valid` on controller parameters. Cross-field rules (campaign dates) via a custom constraint or a service-level check.

**`GlobalExceptionHandler`** (in `shared/web`), returning RFC 7807 `ProblemDetail`:

| Situation | Status |
|---|---|
| Success | 200 / 201 (create) / 204 (delete) |
| Validation errors, malformed JSON, invalid filter syntax | 400 (with field → message map) |
| Missing or invalid token | 401 |
| Wrong role | 403 |
| Entity not found | 404 |
| Unsupported HTTP method | 405 |
| Duplicate SKU/email, FK conflict, insufficient stock | 409 |
| Unexpected exception | 500 (generic message, details logged) |

---

## 9. Pagination

- Use Spring's `Pageable`; return your own `PageResponse<T>` (`content`, `page`, `size`, `totalElements`, `totalPages`).
- Cap `size` (e.g. 100).
- Apply to products, campaigns, customers and orders.

---

## 10. Advanced filtering (DSL)

Lives in `shared/filter` as a reusable module.

**Pipeline:** `filter string → Tokenizer → Parser → AST → Specification<T>`

### 10.1 Grammar (precedence: parentheses > AND > OR)

```
expression  := orExpr
orExpr      := andExpr ( 'OR' andExpr )*
andExpr     := primary ( 'AND' primary )*
primary     := '(' expression ')' | comparison
comparison  := FIELD OP value | FIELD 'in' '(' value (',' value)* ')'
value       := 'quoted string' | number | boolean | bareword
```

### 10.2 Components

- **Tokenizer:** identifiers, operators, string literals (escaped quotes), numbers, parentheses, commas.
- **Parser:** recursive descent producing `FilterNode` (sealed interface with records `ComparisonNode`, `AndNode`, `OrNode`).
- **FieldRegistry** per slice: whitelist mapping API name → entity path + type (e.g. products: `name`, `price`, `stockQuantity`, `category.name`, `tags`). Prevents arbitrary-field access and drives value conversion (BigDecimal, LocalDate, enums).
- **SpecificationBuilder<T>:** walks the AST and builds JPA `Specification`s:
  - `eq ne gt ge lt le` → `equal`, `notEqual`, `greaterThan`, ...
  - `in` → `root.get(f).in(values)`
  - `ct` → `like '%v%'`, `sw` → `like 'v%'`; case-insensitive, with `%` and `_` escaped in user input
  - `cv` → `cb.isMember(value, root.get("tags"))` on the element collection
- Repositories extend `JpaSpecificationExecutor<T>`; `findAll(spec, pageable)` gives filter + pagination + sorting together.

### 10.3 Errors

Syntax errors, unknown fields, operators not allowed for a field type (e.g. `ct` on a number), and bad value types throw `InvalidFilterException` → 400 with a message including the position.

### 10.4 Parser tests

Precedence (`a OR b AND c`), nested parentheses, quoted strings with spaces, empty `in` lists, escaped quotes, injection-looking input, every operator.

### 10.5 Example

```
GET /api/v1/products?filter=(price gt 100 OR tags cv 'sale') AND name ct 'shirt'&page=0&size=20&sort=price,desc
```

---

## 11. Documentation

- springdoc generates the OpenAPI spec. Add `@Tag`, `@Operation(summary=...)`, `@ApiResponse` for 400/401/403/404/409, and `@Schema(example=...)` on DTO fields.
- Document filter syntax and examples in the `filter` parameter description.
- **README.md:**
  - project description and domain
  - ER diagram (Mermaid)
  - architecture section: vertical slices, n-layered inside, enforced by package-private visibility and ArchUnit
  - how to run (`docker compose up -d`, then `./mvnw spring-boot:run`), plus `./mvnw test` and `./mvnw verify` for JUnit tests
  - seeded users and credentials
  - filter syntax with examples
  - link to Swagger UI

---

## 12. Testing

- **Unit tests (JUnit 5 + Mockito):** `PricingService`, discount strategies, order creation rules, filter tokenizer and parser (`@ExtendWith(MockitoExtension.class)`).
- **Web layer (`@WebMvcTest` + JUnit 5 + MockMvc):** validation errors (400), 404, 405, auth (401/403).
- **Repository layer (`@DataJpaTest` + JUnit 5 + H2):** custom queries, JPA Specifications from the filter DSL, Flyway migration compatibility.
- **Integration tests (`@SpringBootTest` + JUnit 5 + MockMvc + H2):** full flow of login → create product → create campaign → assign → create order → verify discount and stock; filter queries against seeded data (`@ActiveProfiles("test")`).
- **Architecture:** ArchUnit tests (`archunit-junit5`, section 4.8), green from day one.
- Tests live in the same slice package structure (`product/ProductServiceTest`).
- Naming follows the Maven convention: `*Test` (Surefire, `./mvnw test`) for fast unit/slice tests; `*IT` (Failsafe, `./mvnw verify`) for full `@SpringBootTest` integration tests.
- Aim for meaningful coverage of services and the filter module, not a coverage number.

---

## 13. Implementation phases

Build **slice by slice, in dependency order**; finish each slice completely (entity → repository → service → controller → tests) before starting the next.

| Phase | Work | Estimate |
|---|---|---|
| **0. Setup** | Initializr project (Maven, Java 21), `pom.xml` with annotation-processor config (section 2.1), Maven Wrapper committed, Git repo, Docker Compose for MariaDB, Flyway baseline, slice package skeleton, `shared` package, ArchUnit test, `.gitignore` (`target/`, IDE files, `.env`), README stub | 0.5 day |
| **1. Shared infrastructure** | `GlobalExceptionHandler`, `PageResponse`, exceptions, OpenAPI config | 0.5 day |
| **2. category + customer slices** | Entities, migrations, DTOs, mappers, services, controllers, validation, JUnit tests | 1.5 days |
| **3. auth + security** | User entity, login/register, JWT service and filter, roles, 401/403 handlers, seed users | 1–1.5 days |
| **4. product slice** | Product CRUD, tags, pagination, `reserveStock`, optimistic locking | 1.5 days |
| **5. campaign slice** | Campaign CRUD, assign/remove products (M:N), activate, active campaigns, `findActiveDiscounts` | 1.5 days |
| **6. order slice** | Pricing + strategies, order creation, stock handling, status changes, use cases | 2 days |
| **7. Filter DSL** | Tokenizer, parser, field registries, specification builder, wire into list endpoints | 2–3 days |
| **8. report slice (optional)** | Campaign performance aggregate | 0.5 day |
| **9. Swagger** | Annotations, bearer auth in UI, examples | 0.5 day |
| **10. Tests and polish** | JUnit integration tests (`*IT`), parser tests, cleanup, README, ER diagram, demo script | 2–3 days |

Total: roughly 14–17 working days of effort.

**If time is short:** finish phases 0–6 and 9 first (all "Must have"), then phase 7 (filter DSL), then extra JUnit tests and the report slice.

Flyway migrations are named by slice for readability (`V2__category.sql`, `V3__product.sql`, `V4__campaign.sql`, ...).

---

## 14. Requirements checklist

| Requirement | Satisfied by |
|---|---|
| POST/PUT/DELETE used correctly | All resource controllers |
| Relational DB, 4+ tables | 9 tables in MariaDB, Flyway-managed |
| M:N relationship | Product ↔ Campaign via `campaign_products` |
| All tables reachable via the API | Section 5.8 |
| JWT login | `/auth/login` + `JwtAuthFilter` |
| Correct status codes (200/404/405/401/403) | `GlobalExceptionHandler` + security handlers |
| Input validation | Bean Validation on DTOs + business-rule checks |
| Pagination | All list endpoints |
| Swagger UI | springdoc at `/swagger-ui.html` |
| N-layer architecture + SOLID | Section 4 (layers inside each slice) |
| Advanced filtering (could have) | Section 10 |

---

## 15. Grading and demo tips

### Clean code points
- Small methods, meaningful names, no business logic in controllers, no entities in responses.
- No commented-out code, no magic strings (use enums and constants), consistent formatting.
- Javadoc on non-obvious parts (filter parser, pricing rules).
- Small commits with clear messages; the repo is part of what gets reviewed.

### Functionality points
- Seeded MariaDB database with realistic data so the demo works immediately: three users (admin, manager, cashier), several categories and products, one active campaign, one expired campaign, a few customers.

### Demo script (5–7 minutes)
1. Show the ER diagram and the slice structure (and the ArchUnit test passing).
2. In Swagger, call an endpoint without a token (401), then log in and authorize.
3. Create a product, and show a 400 on invalid data.
4. Create a campaign and assign the product (M:N).
5. Create an order; show the discount applied and stock decreased.
6. Run a paginated, filtered query: `(price gt 100 OR tags cv 'sale') AND name ct 'shirt'`.
7. Show a 403 using the cashier role on a manager-only endpoint, and a 405 on a wrong method.

---

## 16. Common pitfalls

- N+1 queries on list endpoints (use `@EntityGraph` or fetch joins).
- Infinite JSON recursion from bidirectional relations (avoided by always returning DTOs).
- Forgetting `@Transactional` on multi-step order logic.
- Using `double` for money.
- Committing secrets (JWT key, DB passwords); use environment variables.
- A bloated `shared` package turning the slices back into layers.
- Creating cyclic slice dependencies (especially product ↔ campaign).
- Exceptions from security filters bypassing the global handler (add the entry point and access-denied handler).
- Wrong annotation-processor order in `pom.xml` (Lombok, then `lombok-mapstruct-binding`, then MapStruct), which leaves MapStruct mappers with missing properties.
- H2 vs. MariaDB SQL syntax differences in Flyway scripts: keep migrations standard SQL (or ensure `MODE=MariaDB` supports every statement) so both MariaDB 11 and JUnit H2 tests run the exact same migrations cleanly.
- Forgetting `-parameters` and `-Amapstruct.defaultComponentModel=spring` compiler args (broken parameter names, mappers that are not Spring beans).
- Committing `target/` or a missing Maven Wrapper, so reviewers cannot build with one command.
- MariaDB DDL is **not transactional**: a Flyway migration that fails halfway leaves partial changes behind. Keep migrations small (one table or one concern each) and, in development, recreate the DB volume (`docker compose down -v`) rather than hand-fixing the history.
- Using the wrong Flyway module: MariaDB needs `flyway-mysql` (it covers both MySQL and MariaDB); without it Flyway reports an unsupported database.
- Forgetting `ENGINE=InnoDB`, which silently disables foreign keys on non-InnoDB tables.
- Relying on the default charset instead of `utf8mb4` (Czech characters and emoji in product names can break otherwise).
- Using `GenerationType.AUTO` or `SEQUENCE` for IDs; use `IDENTITY` with `AUTO_INCREMENT` columns.