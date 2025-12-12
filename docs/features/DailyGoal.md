# Daily Goal API

API for managing daily sales goals in the Broker App. Daily goals define target amounts for sales executives
on a daily basis with support for multiple products per goal.

## Base URL

```
/api/v2/mill-mitra/features/daily-goals
```

---

## Data Flow

```
┌─────────────────────┐     ┌─────────────────────┐     ┌─────────────────────┐     ┌─────────────────────┐
│     Controller      │ ──► │       Service       │ ──► │     Repository      │ ──► │      Database       │
│ DailyGoalController │     │  DailyGoalService   │     │   DailyGoalRepo     │     │   DailyGoal Table   │
└─────────────────────┘     └─────────────────────┘     └─────────────────────┘     └─────────────────────┘
        │                           │                           │                           │
        │  DailyGoalRequest         │    DailyGoal Entity       │    SQL Query              │
        │  DailyGoalResponse        │    DailyGoalProducts      │    Execution              │
        ▼                           ▼                           ▼                           ▼
```

### Request/Response Flow:

1. **Controller** receives HTTP request with `DailyGoalRequest` DTO (includes nested products)
2. **Service** processes business logic and maps to `DailyGoal` and `DailyGoalProducts` entities
3. **Repository** executes database operations with cascade for products
4. **Response** returns `DailyGoalResponse` DTO (with UserDTO, RoutesResponse, and products) wrapped in `GlobalResponse`

---

## Endpoints

### 1. Get All Daily Goals

Returns all active (non-deleted) daily goals with pagination and optional filters.

**Endpoint:** `GET /get-all`

**Query Parameters:**

| Parameter        | Type      | Required | Default | Description                          |
|------------------|-----------|----------|---------|--------------------------------------|
| page             | Integer   | No       | -       | Page number (0-based)                |
| size             | Integer   | No       | -       | Number of items per page             |
| salesExecutiveId | Long      | No       | -       | Filter by Sales Executive ID         |
| routeId          | Long      | No       | -       | Filter by Route ID                   |
| goalDate         | LocalDate | No       | -       | Filter by specific date (yyyy-MM-dd) |
| startDate        | LocalDate | No       | -       | Filter by start date range           |
| endDate          | LocalDate | No       | -       | Filter by end date range             |

**Request Example (Basic):**

```http
GET /api/v2/mill-mitra/features/daily-goals/get-all
```

**Request Example (With Pagination):**

```http
GET /api/v2/mill-mitra/features/daily-goals/get-all?page=0&size=10
```

**Request Example (With Date Filter):**

```http
GET /api/v2/mill-mitra/features/daily-goals/get-all?goalDate=2025-12-12
```

**Request Example (With Route and Date Range):**

```http
GET /api/v2/mill-mitra/features/daily-goals/get-all?startDate=2025-12-01&endDate=2025-12-31&salesExecutiveId=101&routeId=5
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
        "route": {
          "id": 5,
          "millId": 1,
          "routeName": "North Zone Route",
          "areaCovered": "Delhi, Gurgaon, Noida",
          "latitude": 28.6139,
          "longitude": 77.2090,
          "radiusInKm": 50.0
        },
        "targetAmount": 5000.00,
        "goalDate": "2025-12-12",
        "products": [
          {
            "id": 1,
            "dailyGoalId": 1,
            "productBagMapping": {
              "id": 5,
              "product": {
                "id": 10,
                "productName": "Wheat Flour",
                "productNameHindi": "गेहूं का आटा"
              },
              "bagWeight": 50.00,
              "productSKU": "Wheat Flour 50 KG"
            },
            "quantity": 100.00,
            "createdAt": "2025-12-12T08:00:00.000",
            "updatedAt": "2025-12-12T08:00:00.000"
          },
          {
            "id": 2,
            "dailyGoalId": 1,
            "productBagMapping": {
              "id": 6,
              "product": {
                "id": 11,
                "productName": "Rice",
                "productNameHindi": "चावल"
              },
              "bagWeight": 25.00,
              "productSKU": "Rice 25 KG"
            },
            "quantity": 50.00,
            "createdAt": "2025-12-12T08:00:00.000",
            "updatedAt": "2025-12-12T08:00:00.000"
          }
        ],
        "createdAt": "2025-12-12T08:00:00.000",
        "updatedAt": "2025-12-12T08:00:00.000",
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
- Supports filtering by specific date or date range
- Fetches goals where `deleted = false`
- Maps User entity to UserDTO for salesExecutive
- Maps Routes entity to RoutesResponse for route
- Maps ProductBagMapping entity to ProductBagMappingDTO for each product
- Returns paginated results with `ContainWithPageInformation` wrapper

---

### 2. Get Daily Goal by ID

Returns a specific daily goal by its ID with all associated products.

**Endpoint:** `GET /get/{id}`

**Path Parameters:**

| Parameter | Type | Required | Description   |
|-----------|------|----------|---------------|
| id        | Long | Yes      | Daily Goal ID |

**Request Example:**

```http
GET /api/v2/mill-mitra/features/daily-goals/get/1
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
    "route": {
      "id": 5,
      "routeName": "North Zone Route",
      "areaCovered": "Delhi, Gurgaon, Noida"
    },
    "targetAmount": 5000.00,
    "goalDate": "2025-12-12",
    "products": [
      {
        "id": 1,
        "dailyGoalId": 1,
        "productBagMapping": {
          "id": 5,
          "productSKU": "Wheat Flour 50 KG",
          "bagWeight": 50.00
        },
        "quantity": 100.00
      }
    ],
    "createdAt": "2025-12-12T08:00:00.000",
    "updatedAt": "2025-12-12T08:00:00.000",
    "createdBy": 1,
    "updatedBy": 1
  }
}
```

**Error Response (Not Found):**

```json
{
  "status": 404,
  "message": "Daily goal not found.",
  "data": null
}
```

---

### 3. Create Daily Goal

Creates a new daily goal with the provided details and associated products.

**Endpoint:** `POST /create`

**Request Body:**

| Field            | Type                          | Required | Description                             |
|------------------|-------------------------------|----------|-----------------------------------------|
| salesExecutiveId | Long                          | Yes      | Sales Executive ID assigned to the goal |
| routeId          | Long                          | Yes      | Route ID for the goal                   |
| targetAmount     | BigDecimal                    | Yes      | Target sales amount for the day         |
| goalDate         | LocalDate                     | Yes      | Date of the goal (yyyy-MM-dd)           |
| products         | List<DailyGoalProductRequest> | No       | List of products with quantities        |

**DailyGoalProductRequest:**

| Field               | Type       | Required | Description                     |
|---------------------|------------|----------|---------------------------------|
| productBagMappingId | Long       | Yes      | Product Bag Mapping ID          |
| quantity            | BigDecimal | Yes      | Target quantity for the product |

**Request Example:**

```http
POST /api/v2/mill-mitra/features/daily-goals/create
Content-Type: application/json

{
  "salesExecutiveId": 102,
  "routeId": 5,
  "targetAmount": 8000.00,
  "goalDate": "2025-12-13",
  "products": [
    {
      "productBagMappingId": 5,
      "quantity": 150.00
    },
    {
      "productBagMappingId": 7,
      "quantity": 75.00
    }
  ]
}
```

**Response Example:**

```json
{
  "status": 201,
  "message": "Operation completed successfully.",
  "data": {
    "id": 2,
    "salesExecutive": {
      "id": 102,
      "username": "jane.smith",
      "firstName": "Jane",
      "lastName": "Smith",
      "email": "jane.smith@example.com"
    },
    "route": {
      "id": 5,
      "routeName": "North Zone Route"
    },
    "targetAmount": 8000.00,
    "goalDate": "2025-12-13",
    "products": [
      {
        "id": 3,
        "dailyGoalId": 2,
        "productBagMapping": {
          "id": 5,
          "productSKU": "Wheat Flour 50 KG"
        },
        "quantity": 150.00
      },
      {
        "id": 4,
        "dailyGoalId": 2,
        "productBagMapping": {
          "id": 7,
          "productSKU": "Rice 25 KG"
        },
        "quantity": 75.00
      }
    ],
    "createdAt": "2025-12-12T12:00:00.000",
    "updatedAt": "2025-12-12T12:00:00.000",
    "createdBy": 1,
    "updatedBy": null
  }
}
```

**Logic:**

- Creates `DailyGoal` entity from request including routeId
- Sets `deleted = false` for the new goal
- Saves the daily goal first
- Creates and saves associated `DailyGoalProducts` entities
- Maps User, Routes, and ProductBagMapping entities to DTOs
- Uses `@Transactional` to ensure atomic operation
- Returns created goal with products as `DailyGoalResponse`

---

### 4. Update Daily Goal

Updates an existing daily goal by ID. Products are replaced if provided.

**Endpoint:** `PUT /update`

**Request Body:**

| Field            | Type                          | Required | Description                  |
|------------------|-------------------------------|----------|------------------------------|
| id               | Long                          | Yes      | Daily Goal ID to update      |
| salesExecutiveId | Long                          | No       | Updated Sales Executive ID   |
| routeId          | Long                          | No       | Updated Route ID             |
| targetAmount     | BigDecimal                    | No       | Updated target amount        |
| goalDate         | LocalDate                     | No       | Updated goal date            |
| products         | List<DailyGoalProductRequest> | No       | Replacement list of products |

**Request Example (Update Target Amount):**

```http
PUT /api/v2/mill-mitra/features/daily-goals/update
Content-Type: application/json

{
  "id": 1,
  "targetAmount": 6000.00
}
```

**Request Example (Update Route and Products):**

```http
PUT /api/v2/mill-mitra/features/daily-goals/update
Content-Type: application/json

{
  "id": 1,
  "routeId": 6,
  "targetAmount": 7000.00,
  "products": [
    {
      "productBagMappingId": 5,
      "quantity": 200.00
    },
    {
      "productBagMappingId": 8,
      "quantity": 100.00
    }
  ]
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
    "route": {
      "id": 6,
      "routeName": "South Zone Route"
    },
    "targetAmount": 7000.00,
    "goalDate": "2025-12-12",
    "products": [
      {
        "id": 5,
        "dailyGoalId": 1,
        "productBagMapping": {
          "id": 5,
          "productSKU": "Wheat Flour 50 KG"
        },
        "quantity": 200.00
      },
      {
        "id": 6,
        "dailyGoalId": 1,
        "productBagMapping": {
          "id": 8,
          "productSKU": "Maida 10 KG"
        },
        "quantity": 100.00
      }
    ],
    "createdAt": "2025-12-12T08:00:00.000",
    "updatedAt": "2025-12-12T14:00:00.000",
    "createdBy": 1,
    "updatedBy": 1
  }
}
```

**Logic:**

- Finds existing goal by ID where `deleted = false`
- Throws `AppException` if not found
- Updates only non-null fields using `PartialUpdateUtil.updateIfNotNull()` including routeId
- If products are provided, clears existing products and adds new ones
- Uses orphanRemoval for automatic cleanup of old products
- Uses `@Transactional` to ensure atomic operation
- Returns updated goal as `DailyGoalResponse`

---

### 5. Delete Daily Goal

Soft deletes a daily goal by ID along with all associated products.

**Endpoint:** `DELETE /delete`

**Query Parameters:**

| Parameter | Type | Required | Description   |
|-----------|------|----------|---------------|
| id        | Long | Yes      | Daily Goal ID |

**Request Example:**

```http
DELETE /api/v2/mill-mitra/features/daily-goals/delete?id=1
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
      "username": "john.doe"
    },
    "route": {
      "id": 6,
      "routeName": "South Zone Route"
    },
    "targetAmount": 7000.00,
    "goalDate": "2025-12-12",
    "products": [],
    "createdAt": "2025-12-12T08:00:00.000",
    "updatedAt": "2025-12-12T15:00:00.000",
    "createdBy": 1,
    "updatedBy": 1
  }
}
```

**Logic:**

- Finds goal by ID where `deleted = false`
- Throws `AppException` if not found
- Sets `deleted = true` on the goal (soft delete)
- Also sets `deleted = true` on all associated products
- Uses `@Transactional` to ensure atomic operation
- Returns deleted goal as `DailyGoalResponse`

---

## Response DTOs Structure

### DailyGoalResponse

```java
public class DailyGoalResponse extends BaseDTO {
    private UserDTO salesExecutive;
    private RoutesResponse route;
    private BigDecimal targetAmount;
    private LocalDate goalDate;
    private List<DailyGoalProductResponse> products;
}
```

### DailyGoalProductResponse

```java
public class DailyGoalProductResponse extends BaseDTO {
    private Long dailyGoalId;
    private ProductBagMappingDTO productBagMapping;
    private BigDecimal quantity;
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

### RoutesResponse (nested in response)

```java
public class RoutesResponse extends BaseDTO {
    private Long millId;
    private String routeName;
    private String areaCovered;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private double radiusInKm;
}
```

---

## Entity Structure

### DailyGoal Entity

```java

@Entity
@Table
public class DailyGoal extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long salesExecutiveId;
    private Long routeId;
    private BigDecimal targetAmount;
    private LocalDate goalDate;

    @JsonManagedReference
    @OneToMany(mappedBy = "dailyGoal", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DailyGoalProducts> products;
}
```

### DailyGoalProducts Entity

```java

@Entity
@Table
public class DailyGoalProducts extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "daily_goal_id", nullable = false)
    @JsonBackReference
    private DailyGoal dailyGoal;

    private Long productBagMappingId;
    private BigDecimal quantity;
}
```

---

## Error Handling

| HTTP Status | Error Message         | Description                          |
|-------------|-----------------------|--------------------------------------|
| 404         | Daily goal not found. | Goal with specified ID doesn't exist |
| 400         | Bad Request           | Invalid request parameters           |
| 500         | Internal Server Error | Unexpected server error              |

---

## Authorization

- **Admin users**: Can view and manage all daily goals
- **Non-admin users**: Can view goals filtered by their permissions

---

## Related APIs

- [Monthly Goal API](./MonthlyGoal.md) - For managing monthly sales goals
- [Routes API](./Routes.md) - For managing geographical routes
- [Data Fetching API](./DataFetching.md) - For fetching sales executives and products

