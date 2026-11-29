# Computer Equipment E-Business Platform

A three-tier Jakarta EE 10 enterprise web application for managing computer equipment inventory, customer records, and purchase orders. Built on GlassFish 7, JPA/EclipseLink, and MySQL with a custom PBKDF2 authentication subsystem.

### Quick Overview

- Manage laptop and smartphone products, customer records, and customer orders
- Separate presentation, business, and data responsibilities using Jakarta EE components
- Model product types with JPA `JOINED` inheritance
- Process orders and stock changes within container-managed JTA transactions
- Provide registration, email verification, login, and account-recovery workflows

## Table of Contents

- [System Architecture](#system-architecture)
- [Object-Oriented Design](#object-oriented-design)
- [Database & Persistence Design](#database--persistence-design)
- [Transaction Management & Concurrency](#transaction-management--concurrency)
- [Security Architecture](#security-architecture)
- [Request Lifecycle](#request-lifecycle)
- [Design Decisions & Trade-offs](#design-decisions--trade-offs)
- [Known Limitations & Production Roadmap](#known-limitations--production-roadmap)
- [Tech Stack](#tech-stack)
- [Getting Started](#getting-started)

---

## System Architecture

### High-Level Design

The application is organised into three logical tiers with no layer-skipping:

| Tier | Main Components | Responsibility |
|---|---|---|
| **Presentation** | JSF 4.0 / Facelets views, CDI backing beans (`@Named`, `@SessionScoped`, `@RequestScoped`), `layout.xhtml` template | Render pages, bind and validate form input, manage navigation |
| **Business** | Stateless EJB services (`@Stateless`): `AuthenticationService`, `CustomerService`, `ProductService`, `CustomerOrderService`, `EmailService` | Apply domain rules, coordinate authentication/email workflows, manage transactional persistence |
| **Data** | JPA 3.1 / EclipseLink ORM, JPQL Named Queries, JOINED Inheritance, `@PrePersist` Callbacks, Auto DDL | Map domain objects to relational tables, persist application state to MySQL 8 (InnoDB) |

**Cross-cutting concerns:** Servlet `AuthenticationFilter` (deny-by-default page access), `PasswordHasher` (PBKDF2), Email Verification (SMTP), Session-scoped user state.

### Detailed Component Architecture

![Detailed Architecture](docs/images/architecture-detailed.png)

### Low-Level Component Map

| Package | Main Classes | Responsibility |
|---|---|---|
| `domain` | `Product` (abstract), `Laptop`, `Smartphone`, `Customer`, `CustomerOrder`, `UserAccount` | JPA entities and domain relationships |
| `service` | `AuthenticationService`, `ProductService`, `CustomerService`, `CustomerOrderService`, `EmailService` | Stateless EJB business services and persistence operations |
| `web` | `AuthenticationView`, `ProductView`, `CustomerView`, `CustomerOrderView` | CDI backing beans - page state, form handling, navigation |
| `security` | `AuthenticationFilter` | Servlet request filtering and authentication-based page gating |
| `util` | `PasswordHasher`, `VerificationCodeGenerator` | Password derivation and secure verification-code generation |

---

## Object-Oriented Design

### Inheritance Hierarchy - Template Method via JPA

![Class Hierarchy](docs/images/class-hierarchy.svg)

The product domain uses an **abstract base class** with two concrete specializations. `Product` defines 11 shared fields (`id`, `brand`, `name`, `price`, `stockQuantity`, etc.) and identity methods (`equals()`, `hashCode()`, `toString()`). Each subclass adds domain-specific attributes:

- **Laptop** - `networkInterface`, `hardDrive`, `ports`, `opticalDrive`
- **Smartphone** - `cellularConnectivity`, `simCard`, `location`

**OOP principles demonstrated:**

| Principle | Implementation |
|---|---|
| **Abstraction** | `Product` is `abstract` - cannot be instantiated directly. Forces callers to work with concrete types while coding against the base type. |
| **Encapsulation** | All entity fields are `protected` (Product) or `private` (subclasses) with accessor methods. `PasswordHasher` is a `final` utility class with a `private` constructor - no state, no instantiation. |
| **Inheritance** | `Laptop` and `Smartphone` extend `Product`, inheriting 11 shared fields and overriding `toString()`. Each adds domain-specific attributes. |
| **Polymorphism** | `ProductService.findAllProducts()` returns `List<Product>` - the query `SELECT p FROM Product p` returns both Laptop and Smartphone instances through JPA polymorphism. `CustomerOrderView.getProductLabel()` uses `instanceof` to determine runtime type for display labels. |

### Entity Identity Contract

Every entity implements `equals()` and `hashCode()` based on the surrogate primary key (`id`), following the JPA specification pattern:

```java
// From Product.java
@Override
public int hashCode() { return Objects.hashCode(this.id); }

@Override
public boolean equals(Object obj) {
    if (this == obj) return true;
    if (obj == null || !(obj instanceof Product)) return false;
    return Objects.equals(this.id, ((Product) obj).id);
}
```

**Design note:** Using `instanceof` rather than `getClass()` in `Product.equals()` allows cross-subclass equality checks (a `Laptop` and `Smartphone` with the same ID would be equal). This is intentional given the JOINED inheritance strategy where the PK is unique across the entire hierarchy in the `PRODUCT` table.

**Caveat:** Two *unsaved* entities (where `id` is still `null`) will be considered equal by this implementation, since `Objects.equals(null, null)` returns `true`. This is a known trade-off of PK-based identity in JPA - it works correctly once entities are persisted and have assigned IDs, but transient entities should not be placed in identity-sensitive collections (`HashSet`, `HashMap` keys) before persistence.

---

## Database & Persistence Design

### JPA Inheritance Strategy: JOINED

![ER Diagram](docs/images/er-diagram.svg)

The system uses `InheritanceType.JOINED`. The diagram above shows the shared `PRODUCT` parent table, the `LAPTOP` and `SMARTPHONE` subtype tables (each with a PK/FK back to `PRODUCT.ID`), the `CUSTOMER` and `CUSTOMER_ORDER` tables with their foreign-key relationships, and the standalone `USER_ACCOUNT` table.

### Why JOINED over SINGLE_TABLE or TABLE_PER_CLASS

| Strategy | Pros | Cons | Verdict |
|---|---|---|---|
| **SINGLE_TABLE** | Fastest queries (no joins). Single table. | All subclass columns nullable. Poor data integrity. Table bloats with new subclasses. | Rejected: data integrity matters more than marginal query speed for an e-commerce system. |
| **JOINED** | Normalized. Each subclass table has only its own columns. Enables NOT NULL constraints on subclass fields (unlike SINGLE_TABLE). Clean schema. | Requires JOIN on polymorphic queries. Slightly slower reads. | **Selected:** Normalized design, constraint-friendly schema, clean extension point for new product types. |
| **TABLE_PER_CLASS** | No joins. No discriminator needed. | Cannot use IDENTITY generation strategy. Polymorphic queries require UNION. No shared FK from orders. | Rejected: incompatible with IDENTITY PK strategy and makes polymorphic order-product relationships complex. |

### JPQL Named Queries vs. Dynamic Queries

All data access uses **compile-time named queries** defined via `@NamedQuery` annotations:

```java
@NamedQuery(name = "Customer.findByName",
            query = "SELECT c FROM Customer c "
                + "WHERE LOWER(c.firstName) LIKE LOWER(:name) "
                + "OR LOWER(c.lastName) LIKE LOWER(:name)")
```

**Why named queries:**
- **Parsed once at deployment** - the persistence provider validates JPQL syntax and builds the query plan during application startup, not at runtime
- **Fail-fast** - a typo in a named query causes a deployment-time error, not a runtime `NullPointerException` buried in production logs
- **Parameterized by default** - using `:name` parameters eliminates SQL injection as a category of vulnerability (the provider handles escaping)
- **Single source of truth** - queries live with their entity class, not scattered across service methods

### Relationship Mapping

| Owning Entity | Mapping | Related Entity | Notes |
|---|---|---|---|
| `Customer` | `@OneToMany(mappedBy="customer", cascade=ALL)` | `CustomerOrder` | Customer exposes its order collection; all lifecycle operations (persist, merge, remove, refresh, detach) propagate to orders |
| `CustomerOrder` | `@ManyToOne` | `Customer` | Each order references one customer |
| `CustomerOrder` | `@ManyToOne` | `Product` | Each order references one product (polymorphic - can be Laptop or Smartphone) |

The most consequential cascade behavior is removal: deleting a customer cascades to delete all their orders. The `Product → CustomerOrder` direction is intentionally not mapped - rather than maintaining a bidirectional collection on the product side, orders for a specific product are queried explicitly through `CustomerOrderService` when needed. This keeps the `Product` entity lightweight and avoids bidirectional synchronization complexity.

### JPA Lifecycle Callbacks

```java
// CustomerOrder.java - auto-sets timestamp and default quantity
@PrePersist
private void onCreate() {
    if (this.orderDate == null) this.orderDate = new Date();
    if (this.quantity == null)  this.quantity = 1;
}

// UserAccount.java - auto-sets registration timestamp
@PrePersist
private void onCreate() {
    this.registeredDate = new Date();
}
```

These enforce domain invariants at the persistence layer regardless of which code path creates the entity.

---

## Transaction Management & Concurrency

### Container-Managed Transactions (CMT)

The stateless EJB services use container-managed JTA transactions. With the default `REQUIRED` transaction attribute, the container starts a transaction when the caller has none, or joins the existing transaction when one is already active.

The order creation method demonstrates why this matters:

```java
// CustomerOrderService.createOrder() - single atomic transaction
public CustomerOrder createOrder(Long customerId, Long productId, Integer quantity) {
    // 1. Validate quantity
    // 2. Resolve customer via JPQL (read within tx)
    // 3. Resolve product via JPQL (read within tx)
    // 4. Check stock >= quantity
    // 5. Decrement stock: product.setStockQuantity(stock - quantity)
    // 6. Persist order: em.persist(order)
    // → Container commits: stock decrement + order insert are atomic
    // → If anything throws: container rolls back both
}
```

**Why this matters:** Steps 5 and 6 must be atomic. If the stock decrement persists but the order insert fails, inventory is silently lost. CMT guarantees all-or-nothing without manual `begin`/`commit`/`rollback` code.

### Order Deletion with Stock Restoration

```java
public boolean deleteOrder(Long orderId) {
    CustomerOrder order = em.find(CustomerOrder.class, orderId);
    Product product = order.getProduct();
    product.setStockQuantity(product.getStockQuantity() + order.getQuantity());
    em.remove(order);
    // → Both stock restoration and order removal in one tx
}
```

### Managed Entity Auto-Flush

Password reset exploits JPA's dirty-checking mechanism:

```java
// AuthenticationService.resetPassword()
UserAccount account = em.find(UserAccount.class, userId);  // managed entity
account.setPasswordHash(newHash);
// No em.merge() or em.flush() needed - the container auto-flushes
// dirty managed entities at transaction commit
```

This is a deliberate design choice: `em.find()` returns a managed entity within the active persistence context, so any setter call dirties the entity, and the container's transaction commit triggers an automatic flush. This reduces boilerplate but requires understanding that entity state changes are implicitly persisted.

### Concurrency Gap: Stock Race Condition

**The stock decrement is not concurrency-safe under concurrent requests.**

| Sequence | Transaction A | Transaction B |
|---|---|---|
| 1. Read | Reads `stock = 5` | Reads `stock = 5` |
| 2. Validate | Requests 3 - check passes (`5 >= 3`) | Requests 4 - check passes against stale value (`5 >= 4`) |
| 3. Calculate | Sets `stock = 2` | Sets `stock = 1` (using the stale read, should have seen 2) |
| 4. Commit | Writes `stock = 2` | Writes `stock = 1` |

**Result:** Final stock is 1, but 7 units were sold against 5 available. This is a **lost-update** scenario.

**Root cause:** The EJB transaction uses the default MySQL/InnoDB isolation level (`REPEATABLE READ`), which prevents dirty reads but does not prevent lost updates on the stock field. There is no `@Version` field on `Product`, so JPA optimistic locking is unavailable.

**Production fixes (in order of recommendation):**

1. **Optimistic locking** - Add `@Version private Long version;` to `Product`. JPA throws `OptimisticLockException` on conflict; the backing bean retries or shows "stock changed, please try again."
2. **Pessimistic locking** - `em.find(Product.class, id, LockModeType.PESSIMISTIC_WRITE)` acquires a row-level `SELECT ... FOR UPDATE` lock. Guarantees correctness but reduces throughput under contention.
3. **Database-level atomic decrement** - Native query: `UPDATE PRODUCT SET STOCK_QUANTITY = STOCK_QUANTITY - :qty WHERE ID = :id AND STOCK_QUANTITY >= :qty`. Check affected rows >= 1. Bypasses JPA caching entirely.

---

## Security Architecture

### Password Storage: PBKDF2WithHmacSHA512

Passwords are never stored in plain text. The `PasswordHasher` utility derives a password hash using PBKDF2-HMAC-SHA512:

| Parameter | Value | Rationale |
|---|---|---|
| Algorithm | PBKDF2WithHmacSHA512 | HMAC-SHA-512 variant - wider 512-bit output. OWASP recommends Argon2id for new applications where available; PBKDF2 is the standard fallback for environments without Argon2 support |
| Iterations | 210,000 | Aligns with OWASP PBKDF2-SHA512 guidelines (recommended minimum: 210,000-220,000). High iteration count makes brute-force impractical by increasing per-attempt computational cost |
| Salt length | 16 bytes (128 bits) | Unique per password via `SecureRandom`. Prevents rainbow table attacks and ensures identical passwords produce different hashes |
| Key length | 512 bits | Full output width of SHA-512. Stored as hex string |
| Storage format | `hex(salt)$hex(hash)` | Salt and hash in one column, `$`-delimited |

### Constant-Time Verification

```java
private static boolean constantTimeEquals(byte[] a, byte[] b) {
    if (a.length != b.length) return false;
    int result = 0;
    for (int i = 0; i < a.length; i++) {
        result |= a[i] ^ b[i];       // XOR accumulates differences
    }
    return result == 0;               // Only 0 if every byte matched
}
```

**Why not `Arrays.equals()`?** Standard array comparison short-circuits on the first mismatch, creating a potential timing side-channel where response time varies based on how many leading bytes match. The XOR-accumulate pattern processes all bytes of equal-length hash values regardless of content, avoiding early-exit leakage. Note: true constant-time guarantees also depend on JVM behavior (JIT compilation, branch prediction), but removing the algorithmic timing variance is the standard first-line defense.

### Deny-by-Default Access Control

![Security Flow](docs/images/security-flow.svg)

The `AuthenticationFilter` implements a **whitelist pattern**: only explicitly listed public pages are accessible without authentication. Any unlisted `.xhtml` page redirects to login.

The filter applies the following rules:

- Static resources (CSS, JS, Faces resources) are allowed through unconditionally
- **Unauthenticated** requests for pages in `PUBLIC_PAGES` (index, login, register, about, recovery) are allowed
- **Unauthenticated** requests for any other `.xhtml` page are redirected to `login.xhtml`
- **Authenticated** users requesting login/register/recovery pages are redirected to the dashboard
- All other authenticated requests are allowed through

**Security property:** Adding a new page without adding it to `PUBLIC_PAGES` defaults to **denied** for unauthenticated users. This is safer than a denylist where forgetting to add a page exposes it. This is authentication-based page gating - not role-based authorization (see [Known Limitations](#known-limitations--production-roadmap)).

### Account Enumeration - Known Gap

The recovery flow *attempts* to prevent enumeration with a generic message when the email is not found:

```java
if (recoveryAccount == null) {
    addInfo("If an account with this email exists, a recovery code has been sent.");
    return null;
}
```

However, when the account *is* found, the response differs - a different message text and a navigation redirect to `account-recovery.xhtml`. An attacker observing the URL change or response body can distinguish the two cases. A production fix would return the same message and navigation outcome for both paths, and add rate limiting on the endpoint.

### Verification Code Security

- Generated via `SecureRandom` (OS entropy), not `java.util.Random` (predictable PRNG)
- 8-character uppercase alphanumeric: 36^8 = 2.8 trillion combinations
- Time-bounded: registration codes expire in 10 minutes, recovery codes in 30 minutes
- Stored in `@SessionScoped` bean (server-side session memory), never in the database or URL

---

## Request Lifecycle

![Request Lifecycle](docs/images/request-lifecycle.svg)

The diagram traces an order submission end-to-end: from the browser POST through the `AuthenticationFilter`, JSF's six lifecycle phases, the CDI backing bean, into the `@Stateless` EJB where a JTA transaction wraps the stock decrement and order insert atomically, through EclipseLink's flush to MySQL, and finally the JSF navigation redirect (PRG pattern). The stock update and order insert participate in the same JTA transaction; transaction atomicity alone does not prevent the concurrent lost-update scenario described in [Transaction Management](#concurrency-gap-stock-race-condition).

---

## Design Decisions & Trade-offs

### 1. Stateless EJBs vs. CDI @ApplicationScoped Beans

**Choice:** `@Stateless` session beans for all service classes.

**Trade-off:** EJB provides container-managed transactions, automatic pooling, and thread safety out of the box. CDI `@ApplicationScoped` beans would require manual `@Transactional` annotations and careful thread-safety management. The overhead of EJB pooling is negligible at this scale, and the declarative transaction guarantee eliminates an entire category of data-corruption bugs.

### 2. @SessionScoped for Authentication State

**Choice:** `AuthenticationView` is `@SessionScoped`, holding the logged-in `UserAccount` reference.

**Trade-off:** Session-scoped beans consume server memory per concurrent user and require `Serializable`. For this application's scale, this is acceptable and simpler than stateless token-based auth (JWT). The session timeout is configured at 30 minutes in `web.xml`.

### 3. Named Entity "CustomerOrder" (not "Order")

**Choice:** The entity is named `CustomerOrder` and maps to `CUSTOMER_ORDER`.

**Reason:** `ORDER` is a reserved word in SQL (`ORDER BY`). Using it as a table name requires quoting in every query, varies across databases (`"ORDER"` in MySQL, `[ORDER]` in SQL Server), and breaks portability. Prefixing with `Customer` makes the domain relationship explicit while avoiding the reserved-word trap entirely.

### 4. Computed getTotalPrice() - Not Persisted

**Choice:** `CustomerOrder.getTotalPrice()` computes `price * quantity` at read time. The total is not stored in the database.

**Trade-off:** This means the total always reflects the current product price. If a product price changes after an order is placed, historical order totals change retroactively. A production system would typically persist the unit price at order time (denormalization) to preserve order history accuracy. The current approach is simpler but trades historical accuracy for simplicity.

### 5. CascadeType.ALL on Customer → Orders

**Choice:** Deleting a customer cascades to delete all their orders.

**Trade-off:** This is correct for this application where orders are lightweight records. In a production e-commerce system, you would typically soft-delete customers (set an `active` flag) and retain order history for auditing, accounting, and legal compliance.

### 6. Servlet Filter vs. Jakarta Security API

**Choice:** Custom `AuthenticationFilter` implementing `jakarta.servlet.Filter`.

**Trade-off:** Jakarta Security (JSR 375 / Security API 3.0) provides declarative `@RolesAllowed` annotations, identity stores, and authentication mechanisms. The custom filter approach is more verbose but provides complete control over the authentication flow, including the redirect logic for authenticated users accessing login pages. It also avoids coupling to a specific security provider implementation.

### 7. Unidirectional Order-to-Product Relationship

**Choice:** `CustomerOrder` holds a `@ManyToOne` reference to `Product`; `Product` has no inverse `@OneToMany` collection of orders.

**Trade-off:** A bidirectional mapping would allow `product.getOrders()`, but maintaining and synchronizing a product-side collection adds complexity - ensuring both sides of the relationship are in sync on add/remove, managing cascade behavior, and dealing with potential `LazyInitializationException` outside a persistence context. The unidirectional approach keeps the `Product` entity focused on product data alone. Orders for a product are queried explicitly through `CustomerOrderService` when needed.

---

## Known Limitations & Production Roadmap

| Area | Current State | Production Improvement |
|---|---|---|
| **Concurrency** | Stock decrement is not concurrency-safe (see [Transaction Management](#concurrency-gap-stock-race-condition)) | Add `@Version` field for optimistic locking |
| **Account Enumeration** | Recovery flow leaks account existence via different messages/navigation (see [Security Architecture](#account-enumeration--known-gap)) | Normalize response message and navigation for both found/not-found paths; add rate limiting |
| **Authorization** | Binary authenticated/unauthenticated - no RBAC | Implement role-based access with Jakarta Security `@RolesAllowed` |
| **Testing** | Manual testing only | Add JUnit 5 + Arquillian integration tests for EJBs, Selenium for UI |
| **Persistence** | `create-tables` DDL - unsafe for production migrations | Switch to Flyway or Liquibase for versioned schema migration |
| **JSF Stage** | `PROJECT_STAGE = Development` (verbose error pages) | Set to `Production` for deployment |
| **Email** | Hardcoded `localhost:2525` SMTP - requires local mail server | Configure via JNDI resource or environment variable |
| **Price Storage** | `Double` for price - floating-point precision errors | Use `BigDecimal` with `@Column(precision=10, scale=2)` |
| **Order History** | Total computed from current price - no price snapshot | Persist `unitPriceAtOrderTime` on `CustomerOrder` |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Platform | Jakarta EE 10 (provided scope - zero bundled dependencies) |
| Presentation | JSF 4.0 (Facelets) · CDI 4.0 (`@Named`, `@SessionScoped`, `@RequestScoped`) |
| Business Logic | EJB 4.0 (`@Stateless` session beans, container-managed JTA) |
| Persistence | JPA 3.1 · EclipseLink (GlassFish default provider) |
| Database | MySQL 8 (InnoDB) · UTF-8 (`utf8mb4_unicode_ci`) |
| Security | PBKDF2WithHmacSHA512 (210K iterations, 512-bit key, XOR-accumulation comparison) |
| Application Server | GlassFish 7 (Jakarta EE 10 reference implementation) |
| Build | Maven 3 · WAR packaging · `maven-war-plugin` 3.4.0 |

**Dependency philosophy:** The only Maven dependency is `jakarta.jakartaee-api` with `provided` scope. Every library - JPA, EJB, CDI, JSF, JavaMail, Servlet API - is supplied by the application server at runtime. The deployed WAR contains zero third-party JARs.

---

## Getting Started

### Prerequisites

- Java 21 (JDK)
- Maven 3.8+
- MySQL 8.0+
- GlassFish 7.x
- MySQL Connector/J 8.4.0 (placed in GlassFish `domains/domain1/lib/`)

### Database Setup

```bash
mysql -u root -p < database/setup.sql
```

This creates the `computer_equipment` database with `utf8mb4_unicode_ci` collation. Tables are auto-generated by EclipseLink on first deployment via `eclipselink.ddl-generation = create-tables`.

### Configure Credentials

Edit `src/main/webapp/WEB-INF/glassfish-resources.xml` and replace the placeholder values with your MySQL credentials:

```xml
<property name="user" value="your_mysql_user"/>
<property name="password" value="your_mysql_password"/>
```

### Build & Deploy

```bash
# Build the WAR
mvn clean package

# Deploy to GlassFish
asadmin deploy target/ComputerEquipment.war
```

The application will be available at `http://localhost:8080/ComputerEquipment/`

### Email Verification

Registration and account recovery require an SMTP server on `localhost:2525`. For development, use a test mail server:

```bash
# Using MailHog (view emails at http://localhost:8025)
docker run -d -p 2525:1025 -p 8025:8025 mailhog/mailhog
```
