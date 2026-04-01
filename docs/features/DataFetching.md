# Data Fetching API

API for fetching data related to goal planning in the Broker App. Provides endpoints to retrieve sales executives and
products for goal planning features.

## Base URL

```
/api/v2/mill-mitra/features/data-fetching
```

---

## Data Flow

```
┌─────────────────────┐     ┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│     Controller      │ ──► │     Service     │ ──► │   Repository    │ ──► │    Database     │
│DataFetchingController│    │  DataFetching   │     │ UserRepo/       │     │  Users/Products │
└─────────────────────┘     └─────────────────┘     │ ProductBagRepo  │     │    Tables       │
        │                           │               └─────────────────┘     └─────────────────┘
        │  Request Params           │    Entity                │
        │  Response DTOs            │    Mapping               │
        ▼                           ▼                          ▼
```

### Request/Response Flow:

1. **Controller** receives HTTP request with query parameters
2. **Service** processes business logic, checks user roles, and fetches data
3. **Repository** executes database operations
4. **Response** returns DTOs wrapped in `GlobalResponse`

---

## Endpoints

### 1. Get All Sales Executives

Returns all sales executives (users with SALE_MANAGER role) with optional search and pagination.

**Endpoint:** `GET /sales-executives`

**Query Parameters:**

| Parameter | Type    | Required | Default | Description                              |
|-----------|---------|----------|---------|------------------------------------------|
| search    | String  | No       | -       | Search string to filter by name/username |
| page      | Integer | No       | -       | Page number (0-based)                    |
| size      | Integer | No       | -       | Number of items per page                 |

**Authorization Logic:**

- If user has **ADMIN** role: Returns all sales executives across all mills
- If user has **non-ADMIN** role: Returns only sales executives from user's associated mills

**Request Example (Basic):**

```http
GET /api/v2/mill-mitra/features/data-fetching/sales-executives
```

**Request Example (With Search):**

```http
GET /api/v2/mill-mitra/features/data-fetching/sales-executives?search=john
```

**Request Example (With Pagination):**

```http
GET /api/v2/mill-mitra/features/data-fetching/sales-executives?page=0&size=10&search=john
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "username": "john_sales",
      "fullName": "John Doe",
      "email": "john@example.com",
      "phone": "9876543210",
      "role": [
        "SALE_MANAGER"
      ],
      "mill": [
        {
          "id": 1,
          "millName": "Mill A",
          "millCode": "MA001"
        }
      ],
      "createdAt": "2025-12-01T10:00:00.000",
      "updatedAt": "2025-12-01T10:00:00.000"
    },
    {
      "id": 2,
      "username": "jane_sales",
      "fullName": "Jane Smith",
      "email": "jane@example.com",
      "phone": "9876543211",
      "role": [
        "SALE_MANAGER"
      ],
      "mill": [
        {
          "id": 1,
          "millName": "Mill A",
          "millCode": "MA001"
        },
        {
          "id": 2,
          "millName": "Mill B",
          "millCode": "MB002"
        }
      ],
      "createdAt": "2025-12-02T11:00:00.000",
      "updatedAt": "2025-12-02T11:00:00.000"
    }
  ]
}
```

**Logic:**

1. Creates pageable object if `page` and `size` are provided, otherwise uses unpaged
2. Checks if current user has ADMIN role:
    - **ADMIN**: Fetches all users with SALE_MANAGER role matching search criteria
    - **Non-ADMIN**: Fetches users with SALE_MANAGER role from user's associated mills only
3. Maps each User entity to UserDTO
4. Populates mill information for each user
5. Collects and sets user roles
6. Returns list of UserDTOs

---

### 2. Get All Products

Returns all products (ProductBagMapping) with optional internal brand filter.

**Endpoint:** `GET /products`

**Query Parameters:**

| Parameter       | Type    | Required | Default | Description                                   |
|-----------------|---------|----------|---------|-----------------------------------------------|
| internalProduct | boolean | No       | false   | If true, returns only internal brand products |

**Request Example (All Products):**

```http
GET /api/v2/mill-mitra/features/data-fetching/products
```

**Request Example (Internal Products Only):**

```http
GET /api/v2/mill-mitra/features/data-fetching/products?internalProduct=true
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "productName": "Premium Atta",
      "productCode": "PA001",
      "bagWeight": 50.0,
      "internalBrand": true,
      "createdAt": "2025-12-01T10:00:00.000",
      "updatedAt": "2025-12-01T10:00:00.000"
    },
    {
      "id": 2,
      "productName": "Standard Maida",
      "productCode": "SM002",
      "bagWeight": 25.0,
      "internalBrand": false,
      "createdAt": "2025-12-02T11:00:00.000",
      "updatedAt": "2025-12-02T11:00:00.000"
    }
  ]
}
```

**Logic:**

1. Checks `internalProduct` parameter:
    - **true**: Fetches only products where `internalBrand = true` and `deleted = false`
    - **false**: Fetches all products where `deleted = false`
2. Maps each ProductBagMapping entity to ProductBagMappingDTO
3. Sets `product` field to null (optimized response)
4. Returns list of ProductBagMappingDTOs

---

## Data Models

### UserDTO

| Field     | Type          | Description               |
|-----------|---------------|---------------------------|
| id        | Long          | User ID                   |
| username  | String        | Username                  |
| fullName  | String        | Full name of the user     |
| email     | String        | Email address             |
| phone     | String        | Phone number              |
| role      | List<String>  | List of user roles        |
| mill      | List<MillDTO> | List of associated mills  |
| createdAt | LocalDateTime | Record creation timestamp |
| updatedAt | LocalDateTime | Record update timestamp   |

### ProductBagMappingDTO

| Field         | Type          | Description                       |
|---------------|---------------|-----------------------------------|
| id            | Long          | Product bag mapping ID            |
| productName   | String        | Name of the product               |
| productCode   | String        | Product code                      |
| bagWeight     | Double        | Weight of the bag                 |
| internalBrand | Boolean       | Whether product is internal brand |
| createdAt     | LocalDateTime | Record creation timestamp         |
| updatedAt     | LocalDateTime | Record update timestamp           |

---

## Error Handling

| HTTP Status | Error Code | Description                  |
|-------------|------------|------------------------------|
| 200         | -          | Success                      |
| 400         | -          | Bad Request - Invalid input  |
| 401         | -          | Unauthorized - Not logged in |
| 403         | -          | Forbidden - Access denied    |
| 500         | -          | Internal Server Error        |

---

## Notes

- **Role-Based Access**: Sales executives endpoint filters data based on current user's role. ADMIN users see all data,
  while non-ADMIN users see only data from their associated mills.
- **Pagination**: Pagination is optional for sales executives endpoint. If not provided, all matching records are
  returned.
- **Internal Products**: The `internalProduct` filter allows separating internal brand products from external ones for
  goal planning purposes.
- **Optimized Response**: Product field in ProductBagMappingDTO is set to null to reduce response payload size.

