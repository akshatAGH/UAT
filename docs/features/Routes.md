# Routes API

API for managing routes in the Broker App. Routes define geographical areas with coordinates and radius for route
planning and goal management.

## Base URL

```
/api/v2/mill-mitra/features/routes
```

---

## Data Flow

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   Controller    │ ──► │     Service     │ ──► │   Repository    │ ──► │    Database     │
│ RoutesController│     │  RoutesService  │     │   RoutesRepo    │     │  Routes Table   │
└─────────────────┘     └─────────────────┘     └─────────────────┘     └─────────────────┘
        │                       │                       │                       │
        │  RoutesRequest        │    Routes Entity      │    SQL Query          │
        │  RoutesResponse       │    Mapping            │    Execution          │
        ▼                       ▼                       ▼                       ▼
```

### Request/Response Flow:

1. **Controller** receives HTTP request with `RoutesRequest` DTO
2. **Service** processes business logic and maps to `Routes` entity
3. **Repository** executes database operations
4. **Response** returns `RoutesResponse` DTO wrapped in `GlobalResponse`

---

## Endpoints

### 1. Get All Routes

Returns all active (non-deleted) routes with pagination and optional millId filter.

**Endpoint:** `GET /get-all`

**Query Parameters:**

| Parameter | Type | Required | Default | Description              |
|-----------|------|----------|---------|--------------------------|
| page      | int  | No       | 0       | Page number (0-based)    |
| size      | int  | No       | 10      | Number of items per page |
| millId    | Long | No       | -       | Filter routes by Mill ID |

**Request Example (Basic):**

```http
GET /api/v2/mill-mitra/features/routes/get-all
```

**Request Example (With Pagination):**

```http
GET /api/v2/mill-mitra/features/routes/get-all?page=0&size=10
```

**Request Example (With Mill Filter):**

```http
GET /api/v2/mill-mitra/features/routes/get-all?page=0&size=10&millId=1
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
        "millId": 1,
        "routeName": "North Zone Route",
        "areaCovered": "Delhi, Gurgaon, Noida",
        "latitude": 28.6139,
        "longitude": 77.2090,
        "radiusInKm": 50.0,
        "createdAt": "2025-12-09T10:30:00.000",
        "updatedAt": "2025-12-09T10:30:00.000",
        "createdBy": 1,
        "updatedBy": 1,
        "associatedMillIds": [
          1,
          2
        ]
      },
      {
        "id": 2,
        "millId": 1,
        "routeName": "West Zone Route",
        "areaCovered": "Mumbai, Pune, Nashik",
        "latitude": 19.0760,
        "longitude": 72.8777,
        "radiusInKm": 75.0,
        "createdAt": "2025-12-09T11:00:00.000",
        "updatedAt": "2025-12-09T11:00:00.000",
        "createdBy": 1,
        "updatedBy": 1,
        "associatedMillIds": [
          1
        ]
      }
    ],
    "pagination": {
      "currentPage": 0,
      "totalItems": 2,
      "totalPages": 1
    }
  }
}
```

**Logic:**

- Creates pageable request with page and size parameters
- If `millId` is provided, filters routes by mill ID
- Fetches routes where `deleted = false`
- Maps each `Routes` entity to `RoutesResponse` DTO
- Returns paginated results with `ContainWithPageInformation` wrapper

---

### 2. Create Route

Creates a new route with the provided details.

**Endpoint:** `POST /create`

**Request Body:**

| Field       | Type       | Required | Description                          |
|-------------|------------|----------|--------------------------------------|
| millId      | Long       | Yes      | Mill ID associated with the route    |
| routeName   | String     | Yes      | Name of the route                    |
| areaCovered | String     | No       | Description of areas covered         |
| latitude    | BigDecimal | No       | Latitude coordinate of route center  |
| longitude   | BigDecimal | No       | Longitude coordinate of route center |
| radiusInKm  | double     | No       | Radius coverage in kilometers        |

**Request Example:**

```http
POST /api/v2/mill-mitra/features/routes/create
Content-Type: application/json

{
  "millId": 1,
  "routeName": "South Zone Route",
  "areaCovered": "Bangalore, Chennai, Hyderabad",
  "latitude": 12.9716,
  "longitude": 77.5946,
  "radiusInKm": 100.0
}
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 3,
    "millId": 1,
    "routeName": "South Zone Route",
    "areaCovered": "Bangalore, Chennai, Hyderabad",
    "latitude": 12.9716,
    "longitude": 77.5946,
    "radiusInKm": 100.0,
    "createdAt": "2025-12-09T12:00:00.000",
    "updatedAt": "2025-12-09T12:00:00.000",
    "createdBy": 1,
    "updatedBy": null,
    "associatedMillIds": [
      1
    ]
  }
}
```

**Logic:**

- Maps `RoutesRequest` to `Routes` entity using ModelMapper
- Sets `deleted = false` for the new route
- Saves entity to database
- Returns created route as `RoutesResponse`

---

### 3. Update Route

Updates an existing route by ID. Only non-null fields are updated (partial update).

**Endpoint:** `PUT /update`

**Request Body:**

| Field       | Type       | Required | Description                          |
|-------------|------------|----------|--------------------------------------|
| id          | Long       | Yes      | ID of the route to update            |
| millId      | Long       | No       | Updated Mill ID                      |
| routeName   | String     | No       | Updated name of the route            |
| areaCovered | String     | No       | Updated description of areas covered |
| latitude    | BigDecimal | No       | Updated latitude coordinate          |
| longitude   | BigDecimal | No       | Updated longitude coordinate         |
| radiusInKm  | double     | No       | Updated radius (only if > 0)         |

**Request Example:**

```http
PUT /api/v2/mill-mitra/features/routes/update
Content-Type: application/json

{
  "id": 3,
  "millId": 2,
  "routeName": "South Zone Route - Extended",
  "radiusInKm": 150.0
}
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 3,
    "millId": 2,
    "routeName": "South Zone Route - Extended",
    "areaCovered": "Bangalore, Chennai, Hyderabad",
    "latitude": 12.9716,
    "longitude": 77.5946,
    "radiusInKm": 150.0,
    "createdAt": "2025-12-09T12:00:00.000",
    "updatedAt": "2025-12-09T12:30:00.000",
    "createdBy": 1,
    "updatedBy": 1,
    "associatedMillIds": [
      1
    ]
  }
}
```

**Error Response (Route Not Found):**

```json
{
  "status": 404,
  "message": "Route not found.",
  "data": null
}
```

**Logic:**

- Finds route by ID where `deleted = false`
- Throws `AppException` if route not found
- Uses `PartialUpdateUtil.updateIfNotNull()` for each field including `millId`
- Updates `radiusInKm` only if value > 0
- Saves updated entity to database
- Returns updated route as `RoutesResponse`

---

### 4. Delete Route (Soft Delete)

Soft deletes a route by marking it as deleted. The route is not permanently removed from the database.

**Endpoint:** `DELETE /delete`

**Query Parameters:**

| Parameter | Type | Required | Description               |
|-----------|------|----------|---------------------------|
| id        | Long | Yes      | ID of the route to delete |

**Request Example:**

```http
DELETE /api/v2/mill-mitra/features/routes/delete?id=3
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 3,
    "millId": 2,
    "routeName": "South Zone Route - Extended",
    "areaCovered": "Bangalore, Chennai, Hyderabad",
    "latitude": 12.9716,
    "longitude": 77.5946,
    "radiusInKm": 150.0,
    "createdAt": "2025-12-09T12:00:00.000",
    "updatedAt": "2025-12-09T13:00:00.000",
    "createdBy": 1,
    "updatedBy": 1,
    "associatedMillIds": [
      1
    ]
  }
}
```

**Error Response (Route Not Found):**

```json
{
  "status": 404,
  "message": "Route not found.",
  "data": null
}
```

**Logic:**

- Finds route by ID where `deleted = false`
- Throws `AppException` if route not found
- Sets `deleted = true` (soft delete)
- Saves updated entity to database
- Returns deleted route details as `RoutesResponse`

---

## Data Models

### Routes Entity

| Field       | Type          | Description                            |
|-------------|---------------|----------------------------------------|
| id          | Long          | Primary key, auto-generated            |
| millId      | Long          | Associated Mill ID                     |
| routeName   | String        | Name of the route                      |
| areaCovered | String        | Description of areas covered by route  |
| latitude    | BigDecimal    | Latitude coordinate of route center    |
| longitude   | BigDecimal    | Longitude coordinate of route center   |
| radiusInKm  | double        | Radius coverage in kilometers          |
| deleted     | boolean       | Soft delete flag (inherited from Base) |
| createdAt   | LocalDateTime | Record creation timestamp (inherited)  |
| updatedAt   | LocalDateTime | Record update timestamp (inherited)    |
| createdBy   | Long          | User ID who created the record         |
| updatedBy   | Long          | User ID who last updated the record    |

### RoutesRequest DTO

| Field       | Type       | Description                          |
|-------------|------------|--------------------------------------|
| id          | Long       | Route ID (required for update)       |
| millId      | Long       | Associated Mill ID                   |
| routeName   | String     | Name of the route                    |
| areaCovered | String     | Description of areas covered         |
| latitude    | BigDecimal | Latitude coordinate of route center  |
| longitude   | BigDecimal | Longitude coordinate of route center |
| radiusInKm  | double     | Radius coverage in kilometers        |

### RoutesResponse DTO

| Field             | Type          | Description                          |
|-------------------|---------------|--------------------------------------|
| id                | Long          | Route ID                             |
| millId            | Long          | Associated Mill ID                   |
| routeName         | String        | Name of the route                    |
| areaCovered       | String        | Description of areas covered         |
| latitude          | BigDecimal    | Latitude coordinate of route center  |
| longitude         | BigDecimal    | Longitude coordinate of route center |
| radiusInKm        | double        | Radius coverage in kilometers        |
| createdAt         | LocalDateTime | Record creation timestamp            |
| updatedAt         | LocalDateTime | Record update timestamp              |
| createdBy         | Long          | User ID who created the record       |
| updatedBy         | Long          | User ID who last updated the record  |
| associatedMillIds | List<Long>    | List of associated mill IDs          |

---

## Error Handling

| HTTP Status | Error Code | Description                 |
|-------------|------------|-----------------------------|
| 200         | -          | Success                     |
| 400         | -          | Bad Request - Invalid input |
| 404         | -          | Route not found             |
| 500         | -          | Internal Server Error       |

---

## Notes

- **Mill ID**: Each route is associated with a specific mill via `millId` field.
- **Soft Delete**: Routes are never permanently deleted. The `deleted` flag is set to `true` to mark them as inactive.
- **Partial Update**: Only non-null fields in the update request are applied. Existing values are preserved for null
  fields.
- **Coordinates**: Latitude and longitude use `BigDecimal` for precision in geographical calculations.
- **Radius**: The `radiusInKm` field defines the coverage area from the center coordinates.
