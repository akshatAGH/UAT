# Daily Wheat Price API

API for managing daily wheat prices. When a price is not set for a specific date, the system automatically falls back to
the latest BhaavBook price.

## Base URL

```
/api/v1/mill-mitra/daily-wheat-price
```

---

## Endpoints

### 1. Get Today's Wheat Price

Returns today's wheat price. Falls back to latest BhaavBook price if not manually set.

**Endpoint:** `GET /today`

**Query Parameters:**

| Parameter | Type | Required | Description          |
|-----------|------|----------|----------------------|
| millId    | Long | No       | Mill ID to filter by |

**Request Example:**

```http
GET /api/v1/mill-mitra/daily-wheat-price/today?millId=1
```

**Response Example (Manual Price):**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "priceDate": "2025-12-05",
    "millId": 1,
    "pricePerQuintal": 2500.00,
    "priceSource": "MANUAL",
    "bhaavBookId": null,
    "isFallback": false,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000"
  }
}
```

**Response Example (Fallback to BhaavBook):**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": null,
    "priceDate": "2025-12-05",
    "millId": 1,
    "pricePerQuintal": 2450.00,
    "priceSource": "BHAAV_BOOK",
    "bhaavBookId": 125,
    "isFallback": true
  }
}
```

---

### 2. Get Wheat Price by Date

Returns wheat price for a specific date.

**Endpoint:** `GET /get-by-date`

**Query Parameters:**

| Parameter | Type      | Required | Description                 |
|-----------|-----------|----------|-----------------------------|
| date      | LocalDate | Yes      | Date in format `yyyy-MM-dd` |
| millId    | Long      | No       | Mill ID to filter by        |

**Request Example:**

```http
GET /api/v1/mill-mitra/daily-wheat-price/get-by-date?date=2025-12-05&millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "priceDate": "2025-12-05",
    "millId": 1,
    "pricePerQuintal": 2500.00,
    "priceSource": "MANUAL",
    "bhaavBookId": null,
    "isFallback": false,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000"
  }
}
```

---

### 3. Get All Wheat Prices

Returns all stored wheat prices.

**Endpoint:** `GET /get-all`

**Query Parameters:**

| Parameter | Type | Required | Description          |
|-----------|------|----------|----------------------|
| millId    | Long | No       | Mill ID to filter by |

**Request Example:**

```http
GET /api/v1/mill-mitra/daily-wheat-price/get-all?millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "priceDate": "2025-12-05",
      "millId": 1,
      "pricePerQuintal": 2500.00,
      "priceSource": "MANUAL",
      "bhaavBookId": null,
      "isFallback": false,
      "createdAt": "2025-12-05T10:30:00.000",
      "updatedAt": "2025-12-05T10:30:00.000"
    },
    {
      "id": 2,
      "priceDate": "2025-12-04",
      "millId": 1,
      "pricePerQuintal": 2480.00,
      "priceSource": "MANUAL",
      "bhaavBookId": null,
      "isFallback": false,
      "createdAt": "2025-12-04T09:15:00.000",
      "updatedAt": "2025-12-04T09:15:00.000"
    }
  ]
}
```

---

### 4. Get Wheat Prices by Date Range

Returns wheat prices within a date range.

**Endpoint:** `GET /get-by-date-range`

**Query Parameters:**

| Parameter | Type      | Required | Description                       |
|-----------|-----------|----------|-----------------------------------|
| startDate | LocalDate | Yes      | Start date in format `yyyy-MM-dd` |
| endDate   | LocalDate | Yes      | End date in format `yyyy-MM-dd`   |
| millId    | Long      | No       | Mill ID to filter by              |

**Request Example:**

```http
GET /api/v1/mill-mitra/daily-wheat-price/get-by-date-range?startDate=2025-12-01&endDate=2025-12-05&millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "priceDate": "2025-12-05",
      "millId": 1,
      "pricePerQuintal": 2500.00,
      "priceSource": "MANUAL",
      "isFallback": false
    },
    {
      "id": 2,
      "priceDate": "2025-12-04",
      "millId": 1,
      "pricePerQuintal": 2480.00,
      "priceSource": "MANUAL",
      "isFallback": false
    },
    {
      "id": 3,
      "priceDate": "2025-12-02",
      "millId": 1,
      "pricePerQuintal": 2450.00,
      "priceSource": "MANUAL",
      "isFallback": false
    }
  ]
}
```

---

### 5. Save Wheat Price

Creates or updates wheat price for a specific date. If a price already exists for the date and mill, it will be updated.

**Endpoint:** `POST /save`

**Request Body:**

| Field           | Type       | Required | Description                              |
|-----------------|------------|----------|------------------------------------------|
| priceDate       | LocalDate  | No       | Date (defaults to today if not provided) |
| millId          | Long       | No       | Mill ID                                  |
| pricePerQuintal | BigDecimal | Yes      | Wheat price per quintal                  |

**Request Example:**

```http
POST /api/v1/mill-mitra/daily-wheat-price/save
Content-Type: application/json

{
  "priceDate": "2025-12-05",
  "millId": 1,
  "pricePerQuintal": 2500.00
}
```

**Response Example:**

```json
{
  "status": 201,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "priceDate": "2025-12-05",
    "millId": 1,
    "pricePerQuintal": 2500.00,
    "priceSource": "MANUAL",
    "bhaavBookId": null,
    "isFallback": false,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000"
  }
}
```

---

### 6. Update Wheat Price

Updates an existing wheat price by ID.

**Endpoint:** `PUT /update`

**Request Body:**

| Field           | Type       | Required | Description                  |
|-----------------|------------|----------|------------------------------|
| id              | Long       | Yes      | ID of the wheat price record |
| priceDate       | LocalDate  | No       | New date                     |
| millId          | Long       | No       | New mill ID                  |
| pricePerQuintal | BigDecimal | No       | New price per quintal        |

**Request Example:**

```http
PUT /api/v1/mill-mitra/daily-wheat-price/update
Content-Type: application/json

{
  "id": 1,
  "pricePerQuintal": 2550.00
}
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "priceDate": "2025-12-05",
    "millId": 1,
    "pricePerQuintal": 2550.00,
    "priceSource": "MANUAL",
    "bhaavBookId": null,
    "isFallback": false,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T11:45:00.000"
  }
}
```

---

### 7. Delete Wheat Price

Soft deletes a wheat price record.

**Endpoint:** `DELETE /delete`

**Query Parameters:**

| Parameter | Type | Required | Description                  |
|-----------|------|----------|------------------------------|
| id        | Long | Yes      | ID of the wheat price record |

**Request Example:**

```http
DELETE /api/v1/mill-mitra/daily-wheat-price/delete?id=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "priceDate": "2025-12-05",
    "millId": 1,
    "pricePerQuintal": 2500.00,
    "priceSource": "MANUAL",
    "bhaavBookId": null,
    "isFallback": false
  }
}
```

---

## Price Source Values

| Value        | Description                                   |
|--------------|-----------------------------------------------|
| `MANUAL`     | Price was manually entered by user            |
| `BHAAV_BOOK` | Price was fetched from BhaavBook as fallback  |
| `NOT_FOUND`  | No price found (neither manual nor BhaavBook) |

---

## Error Responses

### Validation Error (Price Required)

```json
{
  "status": 400,
  "message": "Wheat price per quintal is required.",
  "data": null
}
```

### Entity Not Found

```json
{
  "status": 404,
  "message": "The requested information was not found.",
  "data": null
}
```

