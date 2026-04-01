# Monthly Goal API

API for managing monthly sales goals in the Broker App. Monthly goals define target amounts for sales executives
for specific products on a monthly basis.

## Base URL

```
/api/v2/mill-mitra/features/monthly-goals
```

---

## Data Flow

```
┌─────────────────────┐     ┌─────────────────────┐     ┌─────────────────────┐     ┌─────────────────────┐
│     Controller      │ ──► │       Service       │ ──► │     Repository      │ ──► │      Database       │
│MonthlyGoalController│     │ MonthlyGoalService  │     │  MonthlyGoalRepo    │     │  MonthlyGoal Table  │
└─────────────────────┘     └─────────────────────┘     └─────────────────────┘     └─────────────────────┘
        │                           │                           │                           │
        │  MonthlyGoalRequest       │    MonthlyGoal Entity     │    SQL Query              │
        │  MonthlyGoalResponse      │    Mapping                │    Execution              │
        ▼                           ▼                           ▼                           ▼
```

### Request/Response Flow:

1. **Controller** receives HTTP request with `MonthlyGoalRequest` DTO
2. **Service** processes business logic and maps to `MonthlyGoal` entity
3. **Repository** executes database operations
4. **Response** returns `MonthlyGoalResponse` DTO wrapped in `GlobalResponse`

---

## Endpoints

### 1. Get All Monthly Goals

Returns all active (non-deleted) monthly goals with pagination and optional filters.

**Endpoint:** `GET /get-all`

**Query Parameters:**

| Parameter        | Type    | Required | Default | Description                  |
|------------------|---------|----------|---------|------------------------------|
| page             | Integer | No       | -       | Page number (0-based)        |
| size             | Integer | No       | -       | Number of items per page     |
| salesExecutiveId | Long    | No       | -       | Filter by Sales Executive ID |
| monthOfYear      | Integer | No       | -       | Filter by month (1-12)       |
| year             | Integer | No       | -       | Filter by year (e.g., 2025)  |

**Request Example (Basic):**

```http
GET /api/v2/mill-mitra/features/monthly-goals/get-all
```

**Request Example (With Pagination):**

```http
GET /api/v2/mill-mitra/features/monthly-goals/get-all?page=0&size=10
```

**Request Example (With Filters):**

```http
GET /api/v2/mill-mitra/features/monthly-goals/get-all?page=0&size=10&salesExecutiveId=1&monthOfYear=12&year=2025
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "Content": [
      {
        "id": 1,
        "salesExecutive": {
          "id": 101,
          "username": "john.doe",
          "firstName": "John",
          "lastName": "Doe",
          "email": "john.doe@example.com",
          "phoneNo": "9876543210",
          "profilePic": "https://example.com/profile.jpg",
          "role": [
            "SALES_EXECUTIVE"
          ],
          "mill": [
            {
              "id": 1,
              "millName": "Mill A"
            }
          ]
        },
        "productBagMapping": {
          "id": 5,
          "product": {
            "id": 10,
            "productName": "Wheat Flour",
            "productNameHindi": "गेहूं का आटा"
          },
          "bagWeight": 50.00,
          "productSKU": "Wheat Flour 50 KG",
          "productSKUHindi": "गेहूं का आटा 50 KG"
        },
        "targetAmount": 50000.00,
        "monthOfYear": 12,
        "year": 2025,
        "createdAt": "2025-12-01T10:30:00.000",
        "updatedAt": "2025-12-01T10:30:00.000",
        "createdBy": 1,
        "updatedBy": 1
      }
    ],
    "pagination": {
      "currentPage": 0,
      "totalItems": 1,
      "totalPages": 1
    }
  }
}
```

**Logic:**

- Creates pageable request with page and size parameters
- Admin users can view all goals; non-admin users see filtered results
- Filters by salesExecutiveId, monthOfYear, and year if provided
- Fetches goals where `deleted = false`
- Maps User entity to UserDTO for salesExecutive
- Maps ProductBagMapping entity to ProductBagMappingDTO
- Returns paginated results with `ContainWithPageInformation` wrapper

---

### 2. Get Monthly Goal by ID

Returns a specific monthly goal by its ID.

**Endpoint:** `GET /get/{id}`

**Path Parameters:**

| Parameter | Type | Required | Description     |
|-----------|------|----------|-----------------|
| id        | Long | Yes      | Monthly Goal ID |

**Request Example:**

```http
GET /api/v2/mill-mitra/features/monthly-goals/get/1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "salesExecutive": {
      "id": 101,
      "username": "john.doe",
      "firstName": "John",
      "lastName": "Doe",
      "email": "john.doe@example.com",
      "phoneNo": "9876543210",
      "profilePic": "https://example.com/profile.jpg",
      "role": [
        "SALES_EXECUTIVE"
      ],
      "mill": [
        {
          "id": 1,
          "millName": "Mill A"
        }
      ]
    },
    "productBagMapping": {
      "id": 5,
      "product": {
        "id": 10,
        "productName": "Wheat Flour",
        "productNameHindi": "गेहूं का आटा"
      },
      "bagWeight": 50.00,
      "productSKU": "Wheat Flour 50 KG",
      "productSKUHindi": "गेहूं का आटा 50 KG"
    },
    "targetAmount": 50000.00,
    "monthOfYear": 12,
    "year": 2025,
    "createdAt": "2025-12-01T10:30:00.000",
    "updatedAt": "2025-12-01T10:30:00.000",
    "createdBy": 1,
    "updatedBy": 1
  }
}
```

**Error Response (Not Found):**

```json
{
  "status": 404,
  "message": "Monthly goal not found.",
  "data": null
}
```

---

### 3. Create Monthly Goal

Creates a new monthly goal with the provided details.

**Endpoint:** `POST /create`

**Request Body:**

| Field               | Type       | Required | Description                             |
|---------------------|------------|----------|-----------------------------------------|
| salesExecutiveId    | Long       | Yes      | Sales Executive ID assigned to the goal |
| productBagMappingId | Long       | Yes      | Product Bag Mapping ID for the target   |
| targetAmount        | BigDecimal | Yes      | Target sales amount for the month       |
| monthOfYear         | int        | Yes      | Month of the goal (1-12)                |
| year                | int        | Yes      | Year of the goal (e.g., 2025)           |

**Request Example:**

```http
POST /api/v2/mill-mitra/features/monthly-goals/create
Content-Type: application/json

{
  "salesExecutiveId": 103,
  "productBagMappingId": 7,
  "targetAmount": 60000.00,
  "monthOfYear": 1,
  "year": 2026
}
```

**Response Example:**

```json
{
  "status": 201,
  "message": "Operation completed successfully.",
  "data": {
    "id": 3,
    "salesExecutive": {
      "id": 103,
      "username": "jane.smith",
      "firstName": "Jane",
      "lastName": "Smith",
      "email": "jane.smith@example.com",
      "phoneNo": "9876543211",
      "role": [
        "SALES_EXECUTIVE"
      ],
      "mill": [
        {
          "id": 1,
          "millName": "Mill A"
        }
      ]
    },
    "productBagMapping": {
      "id": 7,
      "product": {
        "id": 12,
        "productName": "Rice",
        "productNameHindi": "चावल"
      },
      "bagWeight": 25.00,
      "productSKU": "Rice 25 KG"
    },
    "targetAmount": 60000.00,
    "monthOfYear": 1,
    "year": 2026,
    "createdAt": "2025-12-12T12:00:00.000",
    "updatedAt": "2025-12-12T12:00:00.000",
    "createdBy": 1,
    "updatedBy": null
  }
}
```

**Logic:**

- Maps `MonthlyGoalRequest` to `MonthlyGoal` entity using ModelMapper
- Sets `deleted = false` for the new goal
- Saves entity to database
- Maps related entities (User, ProductBagMapping) to DTOs
- Returns created goal as `MonthlyGoalResponse`

---

### 4. Update Monthly Goal

Updates an existing monthly goal by ID. Only non-null fields are updated (partial update).

**Endpoint:** `PUT /update`

**Request Body:**

| Field               | Type       | Required | Description                    |
|---------------------|------------|----------|--------------------------------|
| id                  | Long       | Yes      | Monthly Goal ID to update      |
| salesExecutiveId    | Long       | No       | Updated Sales Executive ID     |
| productBagMappingId | Long       | No       | Updated Product Bag Mapping ID |
| targetAmount        | BigDecimal | No       | Updated target amount          |
| monthOfYear         | int        | No       | Updated month (only if > 0)    |
| year                | int        | No       | Updated year (only if > 0)     |

**Request Example:**

```http
PUT /api/v2/mill-mitra/features/monthly-goals/update
Content-Type: application/json

{
  "id": 1,
  "targetAmount": 55000.00
}
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "salesExecutive": {
      "id": 101,
      "username": "john.doe",
      "firstName": "John",
      "lastName": "Doe"
    },
    "productBagMapping": {
      "id": 5,
      "product": {
        "id": 10,
        "productName": "Wheat Flour"
      },
      "bagWeight": 50.00,
      "productSKU": "Wheat Flour 50 KG"
    },
    "targetAmount": 55000.00,
    "monthOfYear": 12,
    "year": 2025,
    "createdAt": "2025-12-01T10:30:00.000",
    "updatedAt": "2025-12-12T14:00:00.000",
    "createdBy": 1,
    "updatedBy": 1
  }
}
```

**Logic:**

- Finds existing goal by ID where `deleted = false`
- Throws `AppException` if not found
- Updates only non-null fields using `PartialUpdateUtil.updateIfNotNull()`
- Updates monthOfYear and year only if provided value > 0
- Saves updated entity
- Returns updated goal as `MonthlyGoalResponse`

---

### 5. Delete Monthly Goal

Soft deletes a monthly goal by ID (sets `deleted = true`).

**Endpoint:** `DELETE /delete`

**Query Parameters:**

| Parameter | Type | Required | Description     |
|-----------|------|----------|-----------------|
| id        | Long | Yes      | Monthly Goal ID |

**Request Example:**

```http
DELETE /api/v2/mill-mitra/features/monthly-goals/delete?id=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "salesExecutive": {
      "id": 101,
      "username": "john.doe",
      "firstName": "John",
      "lastName": "Doe"
    },
    "productBagMapping": {
      "id": 5,
      "productSKU": "Wheat Flour 50 KG"
    },
    "targetAmount": 55000.00,
    "monthOfYear": 12,
    "year": 2025,
    "createdAt": "2025-12-01T10:30:00.000",
    "updatedAt": "2025-12-12T15:00:00.000",
    "createdBy": 1,
    "updatedBy": 1
  }
}
```

**Logic:**

- Finds goal by ID where `deleted = false`
- Throws `AppException` if not found
- Sets `deleted = true` (soft delete)
- Saves entity
- Returns deleted goal as `MonthlyGoalResponse`

---

## Response DTOs Structure

### MonthlyGoalResponse

```java
public class MonthlyGoalResponse extends BaseDTO {
    private UserDTO salesExecutive;
    private ProductBagMappingDTO productBagMapping;
    private BigDecimal targetAmount;
    private int monthOfYear;
    private int year;
}
```

### UserDTO (nested in response)

```java
public class UserDTO extends BaseDTO {
    private String profilePic;
    private String username;
    private String phoneNo;
    private String email;
    private String firstName;
    private String lastName;
    private List<String> role;
    private List<MillDTO> mill;
}
```

### ProductBagMappingDTO (nested in response)

```java
public class ProductBagMappingDTO extends BaseDTO {
    private ProductDTO product;
    private BigDecimal bagWeight;
    private String productSKU;
    private String productSKUHindi;
    // ... other fields
}
```

---

## Entity Structure

### MonthlyGoal Entity

```java

@Entity
@Table
public class MonthlyGoal extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long salesExecutiveId;
    private Long productBagMappingId;
    private BigDecimal targetAmount;
    private int monthOfYear;
    private int year;
}
```

---

## Error Handling

| HTTP Status | Error Message           | Description                          |
|-------------|-------------------------|--------------------------------------|
| 404         | Monthly goal not found. | Goal with specified ID doesn't exist |
| 400         | Bad Request             | Invalid request parameters           |
| 500         | Internal Server Error   | Unexpected server error              |

---

## Authorization

- **Admin users**: Can view and manage all monthly goals
- **Non-admin users**: Can view goals filtered by their permissions

---

## Related APIs

- [Daily Goal API](./DailyGoal.md) - For managing daily sales goals
- [Routes API](./Routes.md) - For managing geographical routes
- [Data Fetching API](./DataFetching.md) - For fetching sales executives and products

