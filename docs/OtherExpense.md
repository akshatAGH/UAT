﻿# Other Expense API

API for managing other expenses based on Chakki/Non-Chakki product types. This is NOT day-based storage - it stores the
current expense configuration.

- **Chakki = false** → Non-Chakki/Bulk product expenses (e.g., MAIDA, SUJI)
- **Chakki = true** → Chakki product expenses (e.g., ATTA)

## Base URL

```
/api/v1/mill-mitra/other-expense
```

---

## Endpoints

### 1. Get Grouped Expenses

Returns expenses grouped by Chakki and Non-Chakki with totals. Matches the two-table format shown in the UI.

**Endpoint:** `GET /get-grouped`

**Query Parameters:**

| Parameter | Type | Required | Description          |
|-----------|------|----------|----------------------|
| millId    | Long | No       | Mill ID to filter by |

**Request Example:**

```http
GET /api/v1/mill-mitra/other-expense/get-grouped?millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "nonChakkiExpenses": {
      "expenses": [
        {
          "id": 1,
          "expenseName": "PACKING MATERIAL",
          "perQtlBulk": 30.00,
          "displayOrder": 1
        },
        {
          "id": 2,
          "expenseName": "ELECT EXP",
          "perQtlBulk": 52.00,
          "displayOrder": 2
        },
        {
          "id": 3,
          "expenseName": "LABOUR COST",
          "perQtlBulk": 23.00,
          "displayOrder": 3
        },
        {
          "id": 4,
          "expenseName": "SALARY",
          "perQtlBulk": 29.00,
          "displayOrder": 4
        },
        {
          "id": 5,
          "expenseName": "REPAIR & MAINTENANCE",
          "perQtlBulk": 14.00,
          "displayOrder": 5
        },
        {
          "id": 6,
          "expenseName": "ADMIN & MARKETING",
          "perQtlBulk": 23.00,
          "displayOrder": 6
        },
        {
          "id": 7,
          "expenseName": "BROKERAGE ON SALE & PURCHASE",
          "perQtlBulk": 11.00,
          "displayOrder": 7
        },
        {
          "id": 8,
          "expenseName": "BANK CHARGES",
          "perQtlBulk": 18.00,
          "displayOrder": 8
        },
        {
          "id": 9,
          "expenseName": "CASH DISCOUNT",
          "perQtlBulk": 54.00,
          "displayOrder": 9
        }
      ],
      "totalPerQtl": 254.00
    },
    "chakkiExpenses": {
      "expenses": [
        {
          "id": 10,
          "expenseName": "PACKING MATERIAL",
          "perQtlBulk": 50.00,
          "displayOrder": 1
        },
        {
          "id": 11,
          "expenseName": "ELECT EXP",
          "perQtlBulk": 52.00,
          "displayOrder": 2
        },
        {
          "id": 12,
          "expenseName": "LABOUR COST",
          "perQtlBulk": 23.00,
          "displayOrder": 3
        },
        {
          "id": 13,
          "expenseName": "SALARY",
          "perQtlBulk": 29.00,
          "displayOrder": 4
        },
        {
          "id": 14,
          "expenseName": "REPAIR & MAINTENANCE",
          "perQtlBulk": 14.00,
          "displayOrder": 5
        },
        {
          "id": 15,
          "expenseName": "ADMIN & MARKETING",
          "perQtlBulk": 23.00,
          "displayOrder": 6
        },
        {
          "id": 16,
          "expenseName": "BROKERAGE ON SALE & PURCHASE",
          "perQtlBulk": 11.00,
          "displayOrder": 7
        },
        {
          "id": 17,
          "expenseName": "BANK CHARGES",
          "perQtlBulk": 18.00,
          "displayOrder": 8
        },
        {
          "id": 18,
          "expenseName": "CASH DISCOUNT",
          "perQtlBulk": 58.00,
          "displayOrder": 9
        }
      ],
      "totalPerQtl": 278.00
    }
  }
}
```

---

### 2. Get Non-Chakki Expenses

Returns only Non-Chakki (Bulk) product expenses.

**Endpoint:** `GET /get-non-chakki`

**Query Parameters:**

| Parameter | Type | Required | Description          |
|-----------|------|----------|----------------------|
| millId    | Long | No       | Mill ID to filter by |

**Request Example:**

```http
GET /api/v1/mill-mitra/other-expense/get-non-chakki?millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 30.00,
      "chakki": false,
      "displayOrder": 1
    },
    {
      "id": 2,
      "millId": 1,
      "expenseName": "ELECT EXP",
      "perQtlBulk": 52.00,
      "chakki": false,
      "displayOrder": 2
    }
  ]
}
```

---

### 3. Get Chakki Expenses

Returns only Chakki product expenses.

**Endpoint:** `GET /get-chakki`

**Query Parameters:**

| Parameter | Type | Required | Description          |
|-----------|------|----------|----------------------|
| millId    | Long | No       | Mill ID to filter by |

**Request Example:**

```http
GET /api/v1/mill-mitra/other-expense/get-chakki?millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 10,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 50.00,
      "chakki": true,
      "displayOrder": 1
    },
    {
      "id": 11,
      "millId": 1,
      "expenseName": "ELECT EXP",
      "perQtlBulk": 52.00,
      "chakki": true,
      "displayOrder": 2
    }
  ]
}
```

---

### 4. Get All Expenses

Returns all expenses sorted by chakki flag and display order.

**Endpoint:** `GET /get-all`

**Query Parameters:**

| Parameter | Type | Required | Description          |
|-----------|------|----------|----------------------|
| millId    | Long | No       | Mill ID to filter by |

**Request Example:**

```http
GET /api/v1/mill-mitra/other-expense/get-all?millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 30.00,
      "chakki": false,
      "displayOrder": 1
    },
    {
      "id": 10,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 50.00,
      "chakki": true,
      "displayOrder": 1
    }
  ]
}
```

---

### 5. Get Expense by ID

Returns a single expense by ID.

**Endpoint:** `GET /get-by-id`

**Query Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id        | Long | Yes      | Expense ID  |

**Request Example:**

```http
GET /api/v1/mill-mitra/other-expense/get-by-id?id=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "millId": 1,
    "expenseName": "PACKING MATERIAL",
    "perQtlBulk": 30.00,
    "chakki": false,
    "displayOrder": 1,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000"
  }
}
```

---

### 6. Create Expense

Creates a new expense entry.

**Endpoint:** `POST /create`

**Request Body:**

| Field        | Type       | Required | Description                       |
|--------------|------------|----------|-----------------------------------|
| millId       | Long       | No       | Mill ID                           |
| expenseName  | String     | Yes      | Name of the expense               |
| perQtlBulk   | BigDecimal | No       | Price per quintal (defaults to 0) |
| chakki       | Boolean    | Yes      | true = Chakki, false = Non-Chakki |
| displayOrder | Integer    | No       | Display order for sorting         |

**Request Example:**

```http
POST /api/v1/mill-mitra/other-expense/create
Content-Type: application/json

{
  "millId": 1,
  "expenseName": "PACKING MATERIAL",
  "perQtlBulk": 30.00,
  "chakki": false,
  "displayOrder": 1
}
```

**Response Example:**

```json
{
  "status": 201,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "millId": 1,
    "expenseName": "PACKING MATERIAL",
    "perQtlBulk": 30.00,
    "chakki": false,
    "displayOrder": 1,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000"
  }
}
```

---

### 7. Update Expense

Updates an existing expense.

**Endpoint:** `PUT /update`

**Request Body:**

| Field        | Type       | Required | Description           |
|--------------|------------|----------|-----------------------|
| id           | Long       | Yes      | Expense ID            |
| millId       | Long       | No       | New mill ID           |
| expenseName  | String     | No       | New expense name      |
| perQtlBulk   | BigDecimal | No       | New price per quintal |
| chakki       | Boolean    | No       | New chakki flag       |
| displayOrder | Integer    | No       | New display order     |

**Request Example:**

```http
PUT /api/v1/mill-mitra/other-expense/update
Content-Type: application/json

{
  "id": 1,
  "perQtlBulk": 35.00
}
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "millId": 1,
    "expenseName": "PACKING MATERIAL",
    "perQtlBulk": 35.00,
    "chakki": false,
    "displayOrder": 1,
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T11:45:00.000"
  }
}
```

---

### 8. Batch Save Expenses

Creates or updates multiple expenses in one request. If `id` is provided, it updates; otherwise, it creates.

**Endpoint:** `POST /batch-save`

**Request Body:** Array of expense objects

**Request Example:**

```http
POST /api/v1/mill-mitra/other-expense/batch-save
Content-Type: application/json

[
  {
    "millId": 1,
    "expenseName": "PACKING MATERIAL",
    "perQtlBulk": 30.00,
    "chakki": false,
    "displayOrder": 1
  },
  {
    "millId": 1,
    "expenseName": "ELECT EXP",
    "perQtlBulk": 52.00,
    "chakki": false,
    "displayOrder": 2
  },
  {
    "millId": 1,
    "expenseName": "LABOUR COST",
    "perQtlBulk": 23.00,
    "chakki": false,
    "displayOrder": 3
  },
  {
    "id": 10,
    "perQtlBulk": 55.00
  }
]
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 30.00,
      "chakki": false,
      "displayOrder": 1
    },
    {
      "id": 2,
      "millId": 1,
      "expenseName": "ELECT EXP",
      "perQtlBulk": 52.00,
      "chakki": false,
      "displayOrder": 2
    },
    {
      "id": 3,
      "millId": 1,
      "expenseName": "LABOUR COST",
      "perQtlBulk": 23.00,
      "chakki": false,
      "displayOrder": 3
    },
    {
      "id": 10,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 55.00,
      "chakki": true,
      "displayOrder": 1
    }
  ]
}
```

---

### 9. Batch Update Expenses

Updates multiple existing expenses in one request. Only updates items with `id` provided; items without `id` are
skipped.

**Endpoint:** `PUT /batch-update`

**Request Body:** Array of expense objects (each must have `id`)

**Request Example:**

```http
PUT /api/v1/mill-mitra/other-expense/batch-update
Content-Type: application/json

[
  {
    "id": 1,
    "perQtlBulk": 35.00
  },
  {
    "id": 2,
    "perQtlBulk": 55.00
  },
  {
    "id": 3,
    "perQtlBulk": 25.00,
    "displayOrder": 5
  }
]
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "millId": 1,
      "expenseName": "PACKING MATERIAL",
      "perQtlBulk": 35.00,
      "chakki": false,
      "displayOrder": 1
    },
    {
      "id": 2,
      "millId": 1,
      "expenseName": "ELECT EXP",
      "perQtlBulk": 55.00,
      "chakki": false,
      "displayOrder": 2
    },
    {
      "id": 3,
      "millId": 1,
      "expenseName": "LABOUR COST",
      "perQtlBulk": 25.00,
      "chakki": false,
      "displayOrder": 5
    }
  ]
}
```

---

### 10. Delete Expense

Soft deletes an expense.

**Endpoint:** `DELETE /delete`

**Query Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id        | Long | Yes      | Expense ID  |

**Request Example:**

```http
DELETE /api/v1/mill-mitra/other-expense/delete?id=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "millId": 1,
    "expenseName": "PACKING MATERIAL",
    "perQtlBulk": 30.00,
    "chakki": false,
    "displayOrder": 1
  }
}
```

---

## Standard Expense Names

Based on the image, these are the standard expense types:

| Expense Name                 | Description                           |
|------------------------------|---------------------------------------|
| PACKING MATERIAL             | Packaging costs                       |
| ELECT EXP                    | Electricity expenses                  |
| LABOUR COST                  | Labor charges                         |
| SALARY                       | Employee salaries                     |
| REPAIR & MAINTENANCE         | Maintenance costs                     |
| ADMIN & MARKETING            | Administrative and marketing expenses |
| BROKERAGE ON SALE & PURCHASE | Brokerage fees                        |
| BANK CHARGES                 | Banking fees                          |
| CASH DISCOUNT                | Cash discount offered                 |

---

## Error Responses

### Validation Error (Name Required)

```json
{
  "status": 400,
  "message": "Expense name is required.",
  "data": null
}
```

### Validation Error (Chakki Required)

```json
{
  "status": 400,
  "message": "Chakki flag (true/false) is required.",
  "data": null
}
```

### Duplicate Error

```json
{
  "status": 400,
  "message": "This expense already exists for the specified configuration.",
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

