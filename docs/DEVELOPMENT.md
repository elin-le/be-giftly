# Development Guide

## Setup Instructions

### Prerequisites

- **JDK 21** — Install via [Adoptium](https://adoptium.net/) or your package manager
- **PostgreSQL 15+** — Install locally or start the repository's Compose service with `docker compose up -d postgres`.
- **Gradle** — Use the included wrapper `./gradlew` (no separate Gradle installation required).

### Initial Setup

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd giftly
   ```

2. **Start the development database**

   From the project root, start the PostgreSQL service defined in `docker-compose.yml`:
   ```bash
   docker compose up -d postgres
   ```

   It listens on `localhost:5433`; this matches the local datasource URL in `src/main/resources/application.yml`. The Compose credentials are for local development only. When using another database, override `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.

3. **Run the application**
   ```bash
   ./gradlew bootRun
   ```

   Flyway will automatically apply all pending migrations on startup. The admin account will be created by `AdminInitializer`.

4. **Verify the setup**
   - Open http://localhost:8080/swagger-ui.html to see the interactive API docs
   - The initial admin is configured by `admin.default.*`; set `ADMIN_DEFAULT_EMAIL`, `ADMIN_DEFAULT_PASSWORD`, `ADMIN_DEFAULT_FULL_NAME`, and `ADMIN_DEFAULT_PHONE` for local use. Existing accounts are not reset at startup.

### IDE Configuration

#### IntelliJ IDEA (Recommended)

1. Open the project root directory
2. Enable **Annotation Processors**:
   - Settings → Build → Compilation → Annotation Processors → ✅ Enable annotation processing
3. Install the **Lombok** plugin if not already installed
4. Import Gradle project: File → New → Project from Existing Sources → Select `build.gradle.kts`

#### VS Code

1. Install the **Extension Pack for Java** by Microsoft
2. Install the **Lombok** annotation processor extension
3. Open the folder and let Gradle sync complete

## Project Conventions

### Package Structure

Each module follows a consistent layered structure:

```
elin.le.giftly.<module>/
├── controller/     # REST controllers (@RestController)
├── dto/            # Request/Response DTOs (Java records)
├── entity/         # JPA entities (@Entity)
├── repository/     # Spring Data JPA repositories
└── service/        # Business logic services
```

### Naming Conventions

| Element | Convention | Example |
|---------|-----------|---------|
| Controllers | `<Domain>Controller` | `OrderController`, `AdminProductController` |
| Services | `<Domain>Service` | `OrderService`, `AdminProductService` |
| Repositories | `<Entity>Repository` | `OrderRepository`, `ProductRepository` |
| Request DTOs | `<Action><Domain>Request` | `CreateOrderRequest`, `UpdateProductRequest` |
| Response DTOs | `<Domain>Response` | `OrderResponse`, `ProductResponse` |
| Entities | `<Domain>` | `Order`, `Product`, `User` |

### DTO Pattern

- **Request DTOs** use Java `record` types with validation annotations:
  ```java
  public record CreateOrderRequest(
      @NotNull UUID addressId,
      UUID visitorId
  ) {}
  ```

  `visitorId` is optional and used for analytics attribution. Shipping fees are calculated by the backend from item policies and the selected address; clients must not include `shippingFee` in this request.

- **Response DTOs** use Java `record` types or classes with constructors:
  ```java
  public record OrderResponse(
      UUID id,
      String orderNumber,
      BigDecimal totalAmount,
      OrderStatus status
  ) {}
  ```

- **ApiResponse\<T\>** wraps all responses for consistency:
  ```java
  {
    "success": true,
    "message": "Order created successfully",
    "data": { ... }
  }
  ```

### Validation

Use Jakarta Bean Validation annotations on request DTOs:

| Annotation | Usage |
|------------|-------|
| `@NotNull` | Field must not be null |
| `@NotBlank` | String must not be blank |
| `@Email` | Valid email format |
| `@Size(min, max)` | String/collection size bounds |
| `@Min`, `@Max` | Numeric bounds |
| `@Positive` | Positive number |
| `@Pattern` | Regex pattern match |

Add `@Valid` to controller method parameters to trigger validation.

## Testing

### Test Structure

Tests mirror the source structure:

Tests are organized by feature under `src/test/java/elin/le/giftly/`; representative areas include authentication, cart, custom gift boxes, order creation and filters, product search/views, reviews, admin workflows, and Flyway migrations. The current suite also includes tests for order email notifications and administrative location data.

### Running Tests

```bash
# Run all tests
./gradlew test

# Run a specific test class
./gradlew test --tests "elin.le.giftly.order.service.OrderEmailNotificationServiceTest"

# Generate HTML and XML coverage reports (test finalizes the report task as well)
./gradlew test jacocoTestReport
```

The HTML report is written to `build/reports/jacoco/test/html/index.html`; the XML report is at `build/reports/jacoco/test/jacocoTestReport.xml`. `./gradlew test` also generates both reports after the test task finishes. Coverage measures code reached by the current tests; it is not a quality threshold and does not replace checking assertions or behavior.

Coverage baseline recorded on 2026-12-08: **160 tests, 0 failures, 1 disabled test; 50.4% line coverage and 40.8% branch coverage**. After the payment/product-option test expansion, an intermediate run had **180 tests, 0 failures, 1 disabled test; 56.7% line coverage (2,285/4,030) and 44.7% branch coverage (710/1,588)**. The prior full run had **240 tests, 0 failures, 1 disabled test; 80.75% line coverage (3,263/4,041) and 65.83% branch coverage (1,048/1,592)**. The latest full run on 2026-12-08 has **241 tests, 0 failures, 1 disabled test; 81.05% line coverage (3,284/4,052) and 66.13% branch coverage (1,058/1,600)**. Line coverage exceeds 80%; branch coverage remains lower and should be improved through tests of uncovered business-logic conditions. These are point-in-time results and should be regenerated after code changes; the disabled application-context test remains a notable integration gap.

### Test Configuration

- Most integration tests use **H2 in-memory database** with `create-drop`; Flyway is disabled in the shared test profile because application migrations use PostgreSQL-specific SQL.
- Migration behavior is covered by dedicated migration tests; some tests use their own H2 configuration.
- `TestConfig` and `TestDataFactory` provide shared test beans and sample data.
- Tests mock external/service dependencies with Mockito and Spring's `@MockitoBean` where a Spring context is required.

### Coverage review

Use the JaCoCo report to find classes and branches that are not exercised:

1. Run `./gradlew test` after the latest code changes.
2. Open `build/reports/jacoco/test/html/index.html` and review coverage by package, class, and line/branch.
3. Prioritize untested order/payment transitions, authorization and validation failures, persistence queries, and external-service error paths; add focused tests before relying on aggregate percentages.

The `GiftlyApplicationTests.contextLoads()` application-context test is currently disabled because the production Flyway migrations are PostgreSQL-specific and the standard test database is H2. Treat that as a known integration-test gap; migration tests do not replace a PostgreSQL-backed end-to-end startup test. Controller delegation and global exception mappings have unit coverage, but these tests do not replace HTTP-level validation, security, and serialization tests.

### Writing Tests

```java
@SpringBootTest
class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private TestDataFactory testDataFactory;

    @Test
    void shouldCreateOrder() {
        // Arrange
        var user = testDataFactory.createUser();
        var product = testDataFactory.createProduct();
        
        // Act
        var order = orderService.createOrder(request);
        
        // Assert
        assertNotNull(order.getId());
        assertEquals(OrderStatus.PENDING, order.getStatus());
    }
}
```

## Database Migrations

### Creating a New Migration

1. Create a new file in `src/main/resources/db/migration/`:
   ```
   V<N>__<description>.sql
   ```
   Where `<N>` is the next version number (e.g., `V4__add_user_avatar.sql`)

2. Write your SQL:
   ```sql
   -- V4: Add avatar column to user table
   ALTER TABLE "user" ADD COLUMN avatar_url VARCHAR(500);
   ```

3. Flyway will automatically apply it on next startup

### Migration Best Practices

- ✅ Always test migrations on a copy of production data
- ✅ Never modify an already-applied migration
- ✅ Use descriptive names (e.g., `V4__add_user_avatar.sql`)
- ❌ Don't drop columns that might still be in use
- ❌ Don't rename tables without a migration plan

## API Development

### Adding a New Endpoint

1. **Create the request/response DTOs** in the module's `dto/` package
2. **Add the endpoint** to the appropriate controller with `@Operation` annotation
3. **Implement the service method** with business logic
4. **Add repository methods** if needed
5. **Write tests** for the new functionality
6. **Verify in Swagger UI** at http://localhost:8080/swagger-ui.html

### Example: Adding a New Endpoint

```java
// 1. DTO
public record UpdateQuantityRequest(
    @NotNull @Positive Integer quantity
) {}

// 2. Controller
@PutMapping("/{id}/quantity")
@Operation(summary = "Update quantity", description = "Update item quantity")
public ResponseEntity<ApiResponse<Product>> updateQuantity(
    @PathVariable UUID id,
    @Valid @RequestBody UpdateQuantityRequest request
) {
    Product product = productService.updateQuantity(id, request.quantity());
    return ResponseEntity.ok(ApiResponse.success("Quantity updated", product));
}

// 3. Service
public Product updateQuantity(UUID id, Integer quantity) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Product not found"));
    product.setStockQuantity(quantity);
    return productRepository.save(product);
}
```

### OpenAPI Annotations

Use SpringDoc annotations for better API documentation:

| Annotation | Purpose |
|------------|---------|
| `@Tag` | Group endpoints in Swagger UI |
| `@Operation` | Describe an endpoint |
| `@Parameter` | Describe a request parameter |
| `@ApiResponse` | Document a response |
| `@SecurityRequirement` | Mark auth requirement |

## Security

### JWT Configuration

JWT settings are defined in `src/main/resources/application.yml` and can be overridden with Spring environment variables:

```bash
JWT_SECRET=<strong-random-secret>
JWT_ACCESS_TOKEN_EXPIRATION=3600000
JWT_REFRESH_TOKEN_EXPIRATION=604800000
```

> ⚠️ **Production:** Use a strong, randomly generated secret key (at least 256 bits). Store it in environment variables or a secrets manager, never in source code.

### Adding New Security Rules

Edit `SecurityConfig.java`:

```java
.authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/auth/**").permitAll()
    .requestMatchers("/api/products/**").permitAll()
    .requestMatchers("/api/categories/**").permitAll()
    .requestMatchers("/api/admin/**").hasRole("ADMIN")
    .requestMatchers("/api/reports/**").hasAnyRole("ADMIN", "MANAGER")  // New rule
    .anyRequest().authenticated()
)
```

## Cloudinary Integration

### Configuration

```bash
CLOUDINARY_CLOUD_NAME=<cloud-name>
CLOUDINARY_API_KEY=<api-key>
CLOUDINARY_API_SECRET=<api-secret>
```

### Usage

```java
@Autowired
private CloudinaryService cloudinaryService;

// Upload image
var result = cloudinaryService.uploadImage(file);
// Returns: { url, secureUrl, publicId }

// Delete image
cloudinaryService.deleteImage(publicId);
```

## Deployment

### Build for Production

```bash
./gradlew bootJar
```

The JAR is output to `build/libs/giftly-0.0.1-SNAPSHOT.jar`.

### Run the JAR

```bash
java -jar build/libs/giftly-0.0.1-SNAPSHOT.jar \
  --spring.datasource.url=jdbc:postgresql://prod-host:5432/giftly \
  --spring.datasource.username=prod_user \
  --spring.datasource.password=prod_password \
  --jwt.secret=production-secret-key
```

### Environment Variables

Spring Boot maps environment variables to properties in `application.yml`. Configure at least the following values for a deployed environment; keep credentials in a secrets manager and never commit them:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://prod-host:5432/giftly
export SPRING_DATASOURCE_USERNAME=prod_user
export SPRING_DATASOURCE_PASSWORD=<database-password>
export JWT_SECRET=<strong-random-secret>
export CLOUDINARY_CLOUD_NAME=<cloud-name>
export CLOUDINARY_API_KEY=<api-key>
export CLOUDINARY_API_SECRET=<api-secret>
export ADMIN_DEFAULT_EMAIL=<admin-email>
export ADMIN_DEFAULT_PASSWORD=<strong-admin-password>
export ADMIN_SECRET_CODE=<secret-code>
export SPRING_MAIL_HOST=<smtp-host>
export SPRING_MAIL_PORT=587
export SPRING_MAIL_USERNAME=<smtp-username>
export SPRING_MAIL_PASSWORD=<smtp-password>
export SPRING_MAIL_SMTP_AUTH=true
export SPRING_MAIL_SMTP_STARTTLS_ENABLE=true
export GIFTLY_ORDER_EMAIL_FROM=<verified-sender-address>
export GIFTLY_ORDER_EMAIL_ADMIN_RECIPIENT=<order-notification-address>
```

`GIFTLY_ORDER_EMAIL_ADMIN_RECIPIENT` falls back to `ADMIN_DEFAULT_EMAIL` when omitted. Order confirmation messages are sent after an admin changes an order to `CONFIRMED`; the customer copy is skipped if the account has no email, while the admin copy uses a separate message. SMTP authentication must have both username and password when enabled. Changing admin environment values does not update an account that already exists.

### Docker Deployment

Create a `Dockerfile`:

```dockerfile
FROM eclipse-temurin:21-jre-alpine
COPY build/libs/giftly-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Build and run:

```bash
docker build -t giftly:latest .
docker run -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/giftly \
  -e SPRING_DATASOURCE_USERNAME=postgres \
  -e SPRING_DATASOURCE_PASSWORD=postgres \
  giftly:latest
```

## Troubleshooting

### Common Issues

| Issue | Solution |
|-------|----------|
| `Connection refused` on PostgreSQL | Ensure PostgreSQL is running and accessible on the configured port |
| Flyway migration fails | Check the startup error and `flyway_schema_history`; back up first and diagnose the failing migration before planning any recovery. Do not clean/reset a database containing data. |
| JWT token invalid | Verify `jwt.secret` is consistent across restarts |
| Cloudinary upload fails | Check API credentials and network connectivity |
| Lombok annotations not processed | Enable annotation processing in your IDE |
| MapStruct mapper is null | Ensure `mapstruct-processor` is in annotationProcessor scope |

### Useful Gradle Commands

```bash
./gradlew build              # Build + test
./gradlew bootRun            # Run development server
./gradlew test               # Run tests only
./gradlew clean              # Clean build output
```

Flyway applies pending migrations automatically at application startup. Database-changing recovery operations must be handled as a deliberate migration/backup procedure, not as routine development troubleshooting.

## Git Workflow

### Branch Naming

```
feature/add-user-avatar
fix/order-cancellation-bug
refactor/cart-service
docs/api-documentation
```

### Commit Messages

Follow conventional commits:

```
feat: add gift box image upload
fix: handle null cart on order creation
docs: update API reference for reviews
refactor: extract price calculation from order service
test: add integration test for cart clearing
```
