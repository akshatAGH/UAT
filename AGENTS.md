# Mill Mitra – Agent Guide

## Overview
Spring Boot 3.2.12 / Java 17 multi-tenant flour-mill management backend. Tenancy unit is the **Mill**. A single deployment serves multiple mills; every entity carries an `associatedMillIds` JSON column that scopes it to one or more mills.

## Build & Run
```bash
# Development
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Local (MySQL on localhost:3306/mill_mitra)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Build JAR
./mvnw clean package -DskipTests
```
Profiles: `local` | `dev` | `prod` | `shyam` — each has its own `application-{profile}.properties`.
Default active profile is `local` (set in `application.properties`).

## Package Layout
All source lives under `com.upheadmanagment.millmitra`. Sub-packages mirror domain modules and are consistent across `controllers/`, `service/`, `entity/`, `repository/`, and `dto/request_response/`:
```
auth  challan  contactmanagement  dashboard  dispatch  features/broker_app
inventory  inward  other  prices  production  sauda  setting  sync  tally
```

## Critical Base Classes
| Class | Role |
|---|---|
| `entity.BaseEntity` | `@MappedSuperclass` + `@Audited` – every entity extends this. Provides `createdAt/updatedAt`, `createdBy/updatedBy`, `recordStatus`, `associatedMillIds` (JSON), `deleted` (boolean). |
| `dto.request_response.BaseDTO` | DTO counterpart with the same fields. All DTOs extend it. |
| `controllers.BaseController` | Interface holding URL constants: `BASE_URL = "/api/v1/mill-mitra"`, `V2_BASE_URL = "/api/v2/mill-mitra"`. All controllers implement it. |
| `service.BaseService` | Large shared-service component (~2100 lines) with entity→DTO mapping utilities, including `mapFromMillEntity()`. Use `@Lazy` when injecting to avoid circular dependencies. |

## Multi-Tenancy & Soft Deletes
- **Mill scoping**: `AssociatedMillsEntityListener` (`@PrePersist`/`@PreUpdate`) auto-sets `associatedMillIds` from `AuthUserDetails.getMills()`. ADMIN sees all mills; other roles are filtered.
- **Soft deletes**: All records use a `deleted` boolean flag. **Never hard-delete**. Repositories universally follow `findAllByDeletedFalse()` / `findByIdAndDeletedFalse(id)` naming. The `RecordStatus` enum (`ACTIVE`, `IN_ACTIVE`, `DELETED`) is a secondary status field.

## Auth & Security
- **JWT Bearer token** – `JwtAuthFilter` extracts the token; `UserAuthProvider.validateToken()` populates `SecurityContextHolder`.
- Authenticated principal: `User` (from `authentication.getPrincipal()`). Mill list + roles live in `AuthUserDetails` (from `authentication.getDetails()`).
- **`@HasRole({"ADMIN"})`** – method/type-level annotation enforced by `RoleAspect`. Available roles: `ADMIN`, `PURCHASE_HEAD`, `PURCHASE_EXECUTIVE`, `LAB_TECHNICIAN`, `UNLOAD_SUPERVISOR`, `SALE_HEAD`, `SALE_MANAGER`, `DISPATCH_SUPERVISOR`, `STORE_KEEPER`, `STORE_HEAD`, `DEPT_HEAD`, `PRODUCTION_EXECUTIVE`, `PRODUCTION_STOCK_MANAGER`, `SECURITY_GUARD`, `TRANSPORT_SUPERVISOR`.

## API Conventions
- **Response wrapper**: Every endpoint returns `GlobalResponse<T>` (`status` int, `data` T, `message` String).
- **URL versioning**: v1 (`/api/v1/mill-mitra/...`) for core endpoints; v2 (`/api/v2/mill-mitra/features/...`) for Broker-App feature endpoints.
- **Dates**: All timestamps in `Asia/Kolkata`; serialised as `yyyy-MM-dd'T'HH:mm:ss.SSS`.
- **`Process_language` header**: Required on all `/api/v1/mill-mitra/` requests (except auth and a few callbacks). Controls i18n; messages defined in `messages.properties` (English) and `messages_hi.properties` (Hindi). Use `MassagesUtil.languageProcess(key)` to resolve.
- **Excluded from interceptor**: `/api/v1/mill-mitra/auth`, WhatsApp/Tally callbacks, voucher preview.

## Custom Annotations
| Annotation | Purpose |
|---|---|
| `@HasRole({"ROLE"})` | AOP role guard on controller methods |
| `@LogApiRequest(type="…")` | Persists request/response to `WhatsAppApiLog` via `LogApiRequestAspect` |
| `@TrackFeature("feature-id")` | Async telemetry via `FeatureUsageAspect` → `TelemetryService.saveLogAsync` |
| `@RequireField` | Field-level validation (null/empty check) via `RequireFieldValidator` |
| `@DynamicScheduler` | Marks methods for runtime-configurable scheduling |

## Exception Handling
Throw domain exceptions; `RestExceptionHandler` (`@RestControllerAdvice`) maps them to `GlobalResponse`:
- `AppException` → 500
- `EntityNotFoundException` → 404
- `InvalidArgumentException`, `RequireFieldValidationException` → 400
- `UserNotAllowException`, `ExecutionNotAllowException` → 403
- `MissingHeaderException` → 400

## JSON Columns & Converters
Lists of IDs stored as MySQL JSON columns use `@Convert(converter = ListSerializerLong.class)`. Booleans in text columns use `BooleanSerializerToString`. Apply `@Column(columnDefinition = "json")` with the appropriate converter when adding new JSON-backed fields.

## External Integrations
| Integration | Config |
|---|---|
| AWS S3 | `BlobStorageConfig`; credentials/bucket in profile properties (`blob.space.*`) |
| Firebase FCM | `FirebaseConfig`; `service_account_key.json` in resources |
| Email (SMTP) | `EmailConfig`; Gmail SMTP via `spring.mail.*` |
| Bucket4j | `RateLimitingFilter` for API rate limiting |
| Hibernate Envers | Auto-audits all `@Audited` entities (every entity via `BaseEntity`) |

## Key Docs
- `docs/` – feature-level API docs (`DailyWheatPrice.md`, `Sauda.md`, `PriceChart.md`, etc.)
- `collections/` – Postman collections for QC and Delivery Challan endpoints

