﻿# Price Chart API

API for generating and storing daily price charts from ExMill prices. The system automatically separates products into:

- **General Products** (internalBrand = true) - Without GST
- **Branded Products** (internalBrand = false) - With GST

## Base URL

```
/api/v1/mill-mitra/price-chart
```

---

## Endpoints

### 1. Get All Price Charts

Returns all price charts ordered by date descending.

**Endpoint:** `GET /get-all`

**Query Parameters:**

| Parameter | Type | Required | Description                                                          |
|-----------|------|----------|----------------------------------------------------------------------|
| millId    | Long | No       | Filter by mill ID (from ExMill table). If not provided, returns all. |

**Request Example:**

```http
GET /api/v1/mill-mitra/price-chart/get-all
```

**Request Example with Mill Filter:**

```http
GET /api/v1/mill-mitra/price-chart/get-all?millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "chartDate": "2025-12-05",
      "chartName": "Daily Price Chart",
      "createdAt": "2025-12-05T10:30:00.000",
      "updatedAt": "2025-12-05T10:30:00.000",
      "expenseChart": [
        {
          "generalProducts": [
            {
              "id": 1,
              "product": "BAKERY MAIDA (KANHA SHYAM) (HDPP BAG)",
              "packageSize": "50",
              "pricePerQuintal": 2981.00,
              "pricePerUnit": 1490.50
            },
            {
              "id": 2,
              "product": "SUGAR (ROSE) (HDPP BAG)",
              "packageSize": "50",
              "pricePerQuintal": 4095.00,
              "pricePerUnit": 2047.50
            }
          ]
        },
        {
          "brandedProduct": [
            {
              "id": 3,
              "product": "KANHA SHYAM MAIDA",
              "packageSize": "20*500GM",
              "pricePerUnit": 17.31,
              "pricePerQuintal": 3461.00,
              "gst": 0.87,
              "netPricePerUnit": 18.17,
              "mrpPerUnit": 38.00
            }
          ]
        }
      ]
    }
  ]
}
```

---

### 2. Get Price Chart by ID

Returns a single price chart by ID.

**Endpoint:** `GET /get-by-id`

**Query Parameters:**

| Parameter | Type | Required | Description    |
|-----------|------|----------|----------------|
| id        | Long | Yes      | Price chart ID |

**Request Example:**

```http
GET /api/v1/mill-mitra/price-chart/get-by-id?id=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "chartDate": "2025-12-05",
    "chartName": "Daily Price Chart",
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000",
    "expenseChart": [
      {
        "generalProducts": [
          {
            "id": 1,
            "product": "BAKERY MAIDA (KANHA SHYAM) (HDPP BAG)",
            "packageSize": "50",
            "pricePerQuintal": 2981.00,
            "pricePerUnit": 1490.50
          }
        ]
      },
      {
        "brandedProduct": [
          {
            "id": 3,
            "product": "KANHA SHYAM MAIDA",
            "packageSize": "20*500GM",
            "pricePerUnit": 17.31,
            "pricePerQuintal": 3461.00,
            "gst": 0.87,
            "netPricePerUnit": 18.17,
            "mrpPerUnit": 38.00
          }
        ]
      }
    ]
  }
}
```

---

### 3. Get Price Charts by Date

Returns all price charts for a specific date.

**Endpoint:** `GET /get-by-date`

**Query Parameters:**

| Parameter | Type      | Required | Description                                                          |
|-----------|-----------|----------|----------------------------------------------------------------------|
| date      | LocalDate | Yes      | Date in format `yyyy-MM-dd`                                          |
| millId    | Long      | No       | Filter by mill ID (from ExMill table). If not provided, returns all. |

**Request Example:**

```http
GET /api/v1/mill-mitra/price-chart/get-by-date?date=2025-12-05
```

**Request Example with Mill Filter:**

```http
GET /api/v1/mill-mitra/price-chart/get-by-date?date=2025-12-05&millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "chartDate": "2025-12-05",
      "chartName": "Daily Price Chart",
      "expenseChart": [
        "..."
      ]
    }
  ]
}
```

---

### 4. Get Price Charts by Date Range

Returns all price charts within a date range.

**Endpoint:** `GET /get-by-date-range`

**Query Parameters:**

| Parameter | Type      | Required | Description                                                          |
|-----------|-----------|----------|----------------------------------------------------------------------|
| startDate | LocalDate | Yes      | Start date in format `yyyy-MM-dd`                                    |
| endDate   | LocalDate | Yes      | End date in format `yyyy-MM-dd`                                      |
| millId    | Long      | No       | Filter by mill ID (from ExMill table). If not provided, returns all. |

**Request Example:**

```http
GET /api/v1/mill-mitra/price-chart/get-by-date-range?startDate=2025-12-01&endDate=2025-12-05
```

**Request Example with Mill Filter:**

```http
GET /api/v1/mill-mitra/price-chart/get-by-date-range?startDate=2025-12-01&endDate=2025-12-05&millId=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": [
    {
      "id": 1,
      "chartDate": "2025-12-05",
      "chartName": "Daily Price Chart",
      "expenseChart": [
        "..."
      ]
    },
    {
      "id": 2,
      "chartDate": "2025-12-04",
      "chartName": "Previous Day Chart",
      "expenseChart": [
        "..."
      ]
    }
  ]
}
```

---

### 5. Create Price Chart

Creates a new price chart from ExMill price IDs. The system automatically:

- Fetches product details from ProductBagMapping
- Calculates prices from ExMillPrice
- Separates products into general (no GST) and branded (with GST)
- Sets MRP initially equal to netPricePerUnit (can be modified)

**Endpoint:** `POST /create`

**Request Body Options:**

#### Option 1: Simple - Just ExMill Price IDs

```json
{
  "chartDate": "2025-12-05",
  "chartName": "Daily Price Chart",
  "exMillPriceIds": [
    1,
    3,
    5,
    7,
    19
  ]
}
```

#### Option 2: With Custom MRP Values

```json
{
  "chartDate": "2025-12-05",
  "chartName": "Daily Price Chart",
  "exMillPriceIds": [
    1,
    3,
    5
  ],
  "items": [
    {
      "exMillPriceId": 7,
      "mrpPerUnit": 38.00
    },
    {
      "exMillPriceId": 19,
      "mrpPerUnit": 45.00
    }
  ]
}
```

#### Option 3: Only Items with Custom MRP

```json
{
  "chartDate": "2025-12-05",
  "chartName": "Daily Price Chart",
  "items": [
    {
      "exMillPriceId": 1,
      "mrpPerUnit": null
    },
    {
      "exMillPriceId": 7,
      "mrpPerUnit": 38.00
    },
    {
      "exMillPriceId": 19,
      "mrpPerUnit": 45.00
    }
  ]
}
```

**Request Fields:**

| Field                 | Type                       | Required    | Description                        |
|-----------------------|----------------------------|-------------|------------------------------------|
| chartDate             | LocalDate                  | No          | Chart date (default to today)      |
| chartName             | String                     | No          | Optional name for the chart        |
| exMillPriceIds        | List`<Long>`               | Conditional | List of ExMill price IDs           |
| items                 | List`<ProductItemRequest>` | Conditional | Items with custom MRP              |
| items[].exMillPriceId | Long                       | Yes         | ExMill price ID                    |
| items[].mrpPerUnit    | BigDecimal                 | No          | Custom MRP (null = use calculated) |

**Response Example:**

```json
{
  "status": 201,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "chartDate": "2025-12-05",
    "chartName": "Daily Price Chart",
    "createdAt": "2025-12-05T10:30:00.000",
    "updatedAt": "2025-12-05T10:30:00.000",
    "expenseChart": [
      {
        "generalProducts": [
          {
            "id": 1,
            "product": "BAKERY MAIDA (KANHA SHYAM) (HDPP BAG)",
            "packageSize": "50",
            "pricePerQuintal": 2981.00,
            "pricePerUnit": 1490.50
          },
          {
            "id": 2,
            "product": "SUGAR (ROSE) (HDPP BAG)",
            "packageSize": "50",
            "pricePerQuintal": 4095.00,
            "pricePerUnit": 2047.50
          }
        ]
      },
      {
        "brandedProduct": [
          {
            "id": 3,
            "product": "KANHA SHYAM MAIDA",
            "packageSize": "20*500GM",
            "pricePerUnit": 17.31,
            "pricePerQuintal": 3461.00,
            "gst": 0.87,
            "netPricePerUnit": 18.17,
            "mrpPerUnit": 38.00
          }
        ]
      }
    ]
  }
}
```

---

### 6. Update Price Chart

Updates an existing price chart. Supports updating chart details, item values, adding new items, and removing items.

**Endpoint:** `PUT /update`

**Request Body Options:**

#### Option 1: Update Chart Details Only

```json
{
  "id": 1,
  "chartDate": "2025-12-06",
  "chartName": "Updated Price Chart"
}
```

#### Option 2: Update MRP Values

```json
{
  "id": 1,
  "itemUpdates": [
    {
      "itemId": 5,
      "mrpPerUnit": 42.00
    },
    {
      "itemId": 8,
      "mrpPerUnit": 50.00,
      "pricePerUnit": 18.50,
      "pricePerQuintal": 3700.00
    }
  ]
}
```

#### Option 3: Add New Items

```json
{
  "id": 1,
  "addExMillPriceIds": [
    10,
    12
  ],
  "addItems": [
    {
      "exMillPriceId": 15,
      "mrpPerUnit": 55.00
    }
  ]
}
```

#### Option 4: Remove Items

```json
{
  "id": 1,
  "removeItemIds": [
    3,
    5
  ]
}
```

#### Option 5: Full Update (All Operations)

```json
{
  "id": 1,
  "chartDate": "2025-12-06",
  "chartName": "Updated Daily Chart",
  "itemUpdates": [
    {
      "itemId": 5,
      "mrpPerUnit": 42.00
    }
  ],
  "addExMillPriceIds": [
    10,
    12
  ],
  "addItems": [
    {
      "exMillPriceId": 15,
      "mrpPerUnit": 55.00,
      "pricePerUnit": 20.00,
      "pricePerQuintal": 4000.00
    }
  ],
  "removeItemIds": [
    3
  ]
}
```

**Request Fields:**

| Field                         | Type                   | Required | Description                  |
|-------------------------------|------------------------|----------|------------------------------|
| id                            | Long                   | Yes      | Price chart ID               |
| chartDate                     | LocalDate              | No       | New chart date               |
| chartName                     | String                 | No       | New chart name               |
| itemUpdates                   | List`<ItemUpdate>`     | No       | Updates to existing items    |
| itemUpdates[].itemId          | Long                   | Yes      | Item ID to update            |
| itemUpdates[].mrpPerUnit      | BigDecimal             | No       | New MRP                      |
| itemUpdates[].pricePerUnit    | BigDecimal             | No       | New price per unit           |
| itemUpdates[].pricePerQuintal | BigDecimal             | No       | New price per quintal        |
| addExMillPriceIds             | List`<Long>`           | No       | ExMill price IDs to add      |
| addItems                      | List`<NewItemRequest>` | No       | New items with custom values |
| removeItemIds                 | List`<Long>`           | No       | Item IDs to remove           |

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "chartDate": "2025-12-06",
    "chartName": "Updated Daily Chart",
    "expenseChart": [
      "..."
    ]
  }
}
```

---

### 7. Add Items to Chart

Add more ExMill prices to an existing price chart.

**Endpoint:** `POST /add-items`

**Query Parameters:**

| Parameter | Type | Required | Description    |
|-----------|------|----------|----------------|
| chartId   | Long | Yes      | Price chart ID |

**Request Body:** Array of ExMill price IDs

**Request Example:**

```http
POST /api/v1/mill-mitra/price-chart/add-items?chartId=1
Content-Type: application/json

[10, 12, 15]
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "chartDate": "2025-12-05",
    "expenseChart": [
      "..."
    ]
  }
}
```

---

### 8. Remove Item from Chart

Remove a single item from a price chart.

**Endpoint:** `DELETE /remove-item`

**Query Parameters:**

| Parameter | Type | Required | Description       |
|-----------|------|----------|-------------------|
| chartId   | Long | Yes      | Price chart ID    |
| itemId    | Long | Yes      | Item ID to remove |

**Request Example:**

```http
DELETE /api/v1/mill-mitra/price-chart/remove-item?chartId=1&itemId=3
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "chartDate": "2025-12-05",
    "expenseChart": [
      "..."
    ]
  }
}
```

---

### 9. Delete Price Chart

Soft deletes a price chart and all its items.

**Endpoint:** `DELETE /delete`

**Query Parameters:**

| Parameter | Type | Required | Description    |
|-----------|------|----------|----------------|
| id        | Long | Yes      | Price chart ID |

**Request Example:**

```http
DELETE /api/v1/mill-mitra/price-chart/delete?id=1
```

**Response Example:**

```json
{
  "status": 200,
  "message": "Operation completed successfully.",
  "data": {
    "id": 1,
    "chartDate": "2025-12-05",
    "chartName": "Daily Price Chart",
    "expenseChart": [
      "..."
    ]
  }
}
```

---

## Response Structure Explanation

### General Products (No GST)

Products where `internalBrand = true` in ProductBagMapping.

| Field           | Description                      |
|-----------------|----------------------------------|
| id              | PriceChartItem ID                |
| product         | Product name from Products table |
| packageSize     | Bag weight (e.g., "50" for 50kg) |
| pricePerQuintal | Price per 100 kg                 |
| pricePerUnit    | Price per bag/unit               |

### Branded Products (With GST)

Products where `internalBrand = false` in ProductBagMapping.

| Field           | Description                       |
|-----------------|-----------------------------------|
| id              | PriceChartItem ID                 |
| product         | Product name from Products table  |
| packageSize     | Package format (e.g., "20*500GM") |
| pricePerUnit    | Base price per unit               |
| pricePerQuintal | Price per 100 kg                  |
| gst             | GST amount per unit               |
| netPricePerUnit | Price + GST                       |
| mrpPerUnit      | MRP (user modifiable)             |

---

## Error Responses

### Validation Error (ExMill Price IDs Required)

```json
{
  "status": 400,
  "message": "At least one Ex-Mill price ID is required to create a price chart.",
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

