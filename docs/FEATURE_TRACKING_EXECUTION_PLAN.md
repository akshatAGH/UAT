Here is the complete, detailed execution plan ready to be saved as `FEATURE_TRACKING_EXECUTION_PLAN.md`.

```markdown
# 🚀 Feature Usage Tracking & Health Monitoring System
## Execution Plan for MillMitra Project

**Version**: 1.0  
**Status**: Draft  
**Target Module**: `com.upheadmanagment.millmitra.telemetry`  
**Configuration Module**: `com.upheadmanagment.millmitra.configuration`

---

## 1. Executive Summary

### 1.1 Objective
To design and implement a robust, non-intrusive backend system that automatically tracks user feature usage via API calls, monitors response health (success/failure/latency), and generates day-wise analytical summaries. The system will include an **R&D innovation layer** for automated anomaly detection and intelligent alerting.

### 1.2 Key Goals
1.  **Visibility**: Know exactly which features are used, by whom, and how often.
2.  **Reliability**: Detect if features are responding correctly or failing in real-time.
3.  **Analytics**: Generate automatic day-wise summaries without manual querying.
4.  **Innovation**: Implement algorithmic anomaly detection to flag performance degradations before users report them.

### 1.3 Technology Stack
-   **Language**: Java 17+
-   **Framework**: Spring Boot 3.x (Latest Stable)
-   **Persistence**: Spring Data JPA (PostgreSQL/MySQL)
-   **Interception**: Spring AOP + Servlet Filters
-   **Concurrency**: Spring Async (`@EnableAsync`) with Custom Thread Pools
-   **Scheduling**: Spring Scheduler (`@EnableScheduling`)
-   **Logging**: SLF4J / Logback

---

## 2. Architecture & Package Structure

To ensure modularity and adherence to Clean Code principles, the new functionality will be isolated in a dedicated `telemetry` package, while configuration remains centralized.

### 2.1 Directory Tree
```text
src/main/java/com/upheadmanagment/millmitra
├── configuration
│   ├── RequestLogConfig.java          # [Existing] Raw HTTP payload logging
│   └── TelemetryConfig.java           # [NEW] Async executors, Scheduler enablement, Filter registration
├── telemetry                          # [NEW MODULE]
│   ├── annotation
│   │   └── TrackFeature.java          # Custom marker annotation
│   ├── aspect
│   │   └── FeatureUsageAspect.java    # AOP logic for business method interception
│   ├── filter
│   │   └── FeatureTrackingFilter.java # Servlet Filter for HTTP status & timing
│   ├── context
│   │   └── TraceContext.java          # ThreadLocal helper for request-scoped data
│   ├── entity
│   │   ├── FeatureUsageLog.java       # JPA Entity: Raw event logs
│   │   └── DailyFeatureSummary.java   # JPA Entity: Aggregated daily stats
│   ├── repository
│   │   ├── FeatureUsageRepository.java
│   │   └── DailySummaryRepository.java
│   ├── service
│   │   ├── TelemetryService.java      # Logic for saving logs asynchronously
│   │   └── AnomalyDetectionService.java # [R&D] Statistical analysis & alerting
│   ├── scheduler
│   │   └── DailySummaryScheduler.java # Cron job for aggregation
│   └── dto
│       └── FeatureStatsDTO.java       # Data Transfer Objects for API responses
└── MillMitraApplication.java
```

### 2.2 Data Flow Diagram
1.  **Request Arrives** → `FeatureTrackingFilter` captures Start Time, URI, Method.
2.  **Controller Execution** → `@TrackFeature` triggers `FeatureUsageAspect`.
3.  **Aspect Logic** → Proceeds with business logic. On completion/exception, it calculates Duration and Success Status.
4.  **Async Dispatch** → Aspect calls `TelemetryService.saveLog()` via `@Async`.
5.  **Database** → Log saved to `feature_usage_logs`.
6.  **Nightly Job** → `DailySummaryScheduler` runs at 00:05 AM.
7.  **Aggregation** → Reads previous day's logs, calculates averages/rates, saves to `daily_feature_summaries`.
8.  **Anomaly Check** → Compares new stats against 7-day moving average; triggers alert if deviation > threshold.

---

## 3. Detailed Execution Phases

### Phase 1: Foundation & Data Modeling (Days 1-2)
**Goal**: Establish the database schema and asynchronous infrastructure.

| ID | Task | Package | Technical Details | Acceptance Criteria |
|---|---|---|---|---|
| **P1.1** | **Create Entities** | `telemetry.entity` | Define `FeatureUsageLog` (id, featureId, userId, endpoint, method, isSuccess, durationMs, statusCode, errorMessage, timestamp). Define `DailyFeatureSummary` (date, featureId, totalCount, successCount, avgDuration, errorRate). | Tables generated in DB via Hibernate. |
| **P1.2** | **Define Repositories** | `telemetry.repository` | Create interfaces extending `JpaRepository`. Add custom query: `findAggregateByDateAndFeature`. | Interfaces compile and inject successfully. |
| **P1.3** | **Async Configuration** | `configuration` | Create `TelemetryConfig.java`. Add `@EnableAsync`. Define `ThreadPoolTaskExecutor` bean named `telemetryExecutor` (Core: 5, Max: 10, Queue: 100). | Async tasks run on separate threads (verify via thread name). |
| **P1.4** | **Context Holder** | `telemetry.context` | Implement `TraceContext` using `ThreadLocal<Long> startTime` and `ThreadLocal<String> featureId`. Add `clear()` method. | Context data persists across Filter → Aspect → Service in same thread. |

### Phase 2: Core Interception Logic (Days 3-5)
**Goal**: Implement the mechanism to capture data without blocking user requests.

| ID | Task | Package | Technical Details | Acceptance Criteria |
|:---|:---|:---|:---|:---|
| **P2.1** | **Custom Annotation** | `telemetry.annotation` | Create `@TrackFeature(String value)`. Retention: RUNTIME, Target: METHOD. | Annotation can be placed on Controller methods. |
| **P2.2** | **AOP Aspect** | `telemetry.aspect` | Create `@Aspect`. Define `@Around("@annotation(trackFeature)")`. Logic: Start timer → `proceed()` → Catch Exception → Calculate Duration → Call Service. | Logs created for methods marked with annotation. Exceptions recorded as failures. |
| **P2.3** | **Request Filter** | `telemetry.filter` | Implement `OncePerRequestFilter`. Wrap `HttpServletResponse` to capture status code after chain proceeds. Set `TraceContext` start time. | Response status codes (200, 400, 500) captured accurately. |
| **P2.4** | **Filter Registration** | `configuration` | In `TelemetryConfig`, register `FeatureTrackingFilter` via `FilterRegistrationBean`. Set order to `LOWEST_PRECEDENCE - 10`. | Filter executes in correct order (after Security, before Dispatcher). |

### Phase 3: Analytics & R&D Innovation (Days 6-8)
**Goal**: Transform raw data into intelligence. This is the core "Research" component.

| ID | Task | Package | Technical Details | Acceptance Criteria |
|:---|:---|:---|:---|:---|
| **P3.1** | **Telemetry Service** | `telemetry.service` | Implement `saveLogAsync()`. Map context data + aspect results to Entity. Use `@Async("telemetryExecutor")`. | Logs saved without increasing API response time noticeably. |
| **P3.2** | **Scheduler Job** | `telemetry.scheduler` | Create `DailySummaryScheduler`. Use `@Scheduled(cron = "0 5 0 * * ?")`. Query raw logs for `T-1` day. | Job runs automatically at 00:05 AM. Summary rows created. |
| **P3.3** | **Anomaly Detection** | `telemetry.service` | **R&D Core**: Implement algorithm. <br>1. Fetch last 7 days avg duration & error rate.<br>2. Calculate Standard Deviation (σ).<br>3. If Today's Value > (Mean + 2σ), flag as Anomaly. | System correctly identifies synthetic spikes in test data. |
| **P3.4** | **Alerting Mechanism** | `telemetry.service` | Create `AlertService`. If anomaly detected, log `WARN` with details. Prepare interface for Email/Slack integration. | Alert messages appear in application logs. |

### Phase 4: API Exposure & Visualization (Days 9-10)
**Goal**: Make the data accessible to admins/frontends.

| ID | Task | Package | Technical Details | Acceptance Criteria |
|:---|:---|:---|:---|:---|
| **P4.1** | **Admin Controller** | `controller` (Existing) | Add `GET /api/admin/features/summary?date=YYYY-MM-DD`. Add `GET /api/admin/features/alerts`. | Endpoints return JSON data. |
| **P4.2** | **DTO Mapping** | `telemetry.dto` | Create `FeatureStatsDTO` (featureName, totalCalls, successRate%, avgLatencyMs). Map Entity → DTO. | Response JSON matches expected frontend schema. |
| **P4.3** | **Documentation** | Root | Update `README.md` with usage instructions for `@TrackFeature`. | Developers know how to use the new system. |

### Phase 5: Testing, Optimization & Refinement (Days 11-12)
**Goal**: Ensure production readiness.

| ID | Task | Package | Technical Details | Acceptance Criteria |
|:---|:---|:---|:---|:---|
| **P5.1** | **Load Testing** | - | Use JMeter/Wrk to simulate 500 req/sec. Monitor DB connection pool and Thread Pool queue. | API latency increase < 50ms. No dropped logs. |
| **P5.2** | **Unit Tests** | `src/test` | Write tests for `AnomalyDetectionService` math. Mock repositories for Scheduler test. | Code coverage > 80% for telemetry package. |
| **P5.3** | **Code Cleanup** | All | Review variable naming, remove unused imports, add JavaDocs. Ensure no tight coupling. | Code passes static analysis (SonarQube/Checkstyle). |

---

## 4. R&D Innovation Specifications

To classify this as a **Research-Based Project**, the following algorithms must be implemented in `AnomalyDetectionService`:

### 4.1 Dynamic Baseline Learning
Instead of static thresholds (e.g., "Fail if error > 5%"), the system learns normal behavior.
*   **Input**: Last 7 days of `avgDuration` and `errorRate`.
*   **Calculation**:
    *   $ \mu $ (Mean) = Average of last 7 days.
    *   $ \sigma $ (Standard Deviation) = Variance of last 7 days.
    *   $ Threshold_{upper} = \mu + (2 \times \sigma) $.
*   **Logic**: If today's metric > $ Threshold_{upper} $, trigger **Anomaly Alert**.

### 4.2 Automated Root Cause Categorization
*   **Input**: `errorMessage` strings from failed logs.
*   **Logic**: Simple NLP/Keyword frequency analysis.
    *   Contains "Timeout" / "Connection" → Category: **Infrastructure**.
    *   Contains "NullPointer" / "ConstraintViolation" → Category: **Code Bug**.
    *   Contains "Validation" / "Not Found" → Category: **User Input**.
*   **Output**: Summary report includes breakdown of failure types.

### 4.3 Self-Healing Recommendations
*   **Logic**: Based on the category and metric type.
    *   *Scenario*: High Latency + Infrastructure Error.
    *   *Recommendation*: "Detected DB latency spike. Suggest checking connection pool size or database indexes."
    *   *Scenario*: High Error Rate + User Input.
    *   *Recommendation*: "High validation failures. Review recent frontend changes or API documentation."

---

## 5. Best Practices & Guidelines

### 5.1 Clean Code Principles
*   **Single Responsibility**: Filters handle HTTP, Aspects handle Business Logic timing, Services handle DB.
*   **Open/Closed Principle**: New features can be tracked simply by adding `@TrackFeature`; no modification to core logging logic required.
*   **Dependency Injection**: All components (Repositories, Services) injected via Constructor Injection.

### 5.2 Performance Optimization
*   **Asynchronous Logging**: Never write to DB in the main request thread. Always use `@Async`.
*   **Batch Processing**: The Scheduler should process logs in batches if the volume is high (use pagination in JPQL).
*   **Data Retention Policy**:
    *   `feature_usage_logs`: Retain for 30 days (then archive/delete).
    *   `daily_feature_summaries`: Retain indefinitely.

### 5.3 Security & Privacy
*   **PII Masking**: Ensure `errorMessage` does not contain passwords, tokens, or sensitive user PII before saving.
*   **Access Control**: Admin APIs (`/api/admin/...`) must be secured with appropriate Role-based access (e.g., `ROLE_ADMIN`).

### 5.4 Naming Conventions
*   **Classes**: `PascalCase` (e.g., `FeatureUsageAspect`).
*   **Methods**: `camelCase` (e.g., `calculateDailySummary`).
*   **Constants**: `UPPER_SNAKE_CASE` (e.g., `ANOMALY_THRESHOLD_SIGMA`).
*   **Database Tables**: `snake_case` (e.g., `feature_usage_logs`).

---

## 6. Immediate Next Steps (Day 1 Checklist)

1.  [ ] **Git Setup**:
    ```bash
    git checkout -b feature/telemetry-system
    ```
2.  [ ] **Directory Creation**:
    Create all folders listed in Section 2.1 under `src/main/java/com/upheadmanagment/millmitra`.
3.  [ ] **Database Script**:
    Create `schema.sql` or Flyway migration `V1__create_telemetry_tables.sql` with the table definitions.
4.  [ ] **Configuration**:
    Create `TelemetryConfig.java` and enable `@EnableAsync` and `@EnableScheduling`.
5.  [ ] **Proof of Concept**:
    Create `TraceContext`, apply `@TrackFeature` to a dummy endpoint, and verify a log entry appears in the console.
