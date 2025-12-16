## Base URL

```
/api/v1/sauda

```

---

## Endpoints

### 1. Create draft bhaav

Creates a draft bhaav 

**Endpoint:** `POST /api/v1/mill-mitra/sauda/create-draft`

**Query Parameters:**

```json

```
**Request Example:**
```
{
  "state": 0,
  "price": 0.0,
  "trucks": 0,
  "expectedDeliveryDate": "2024-12-25T00:00:00.000",
  "isActive": true,
  "requestType": "INDIVIDUAL",
  "brokerIds": [
    0
  ],
  "partyIds": [
    0
  ],
  "segmentIds": [
    0
  ],
  "draft": false,
  "approved": false
}
```

**Response Example:**

```json

```

---


### 2. Update draft bhaav

Updates a draft bhaav

**Endpoint:** `PUT /api/v1/mill-mitra/sauda/update-draft`

**Query Parameters:**

```json

```
**Request Example:**

```json
{
	"id": 1,
	"price" : 53241,
	"approved":true
}
```
**Response Example:**

```json

```

---

### 3. Draft process

Convert Draft → Final BhaavBook

**Endpoint:** `PUT /api/v1/mill-mitra/sauda/draft-process`

**Query Parameters:**

```json

```
**Request Example:**

```json
{
	"id": 5,
	"brokerIds": [
		2,
		8,
		22
	],
	"partyIds": [
		1,
		2
	],
	"segmentIds": [
		13,
		16
	]
}
```
**Response Example:**

```json

```

---

### 4. Get all draft bhaav books by Date of a logged-in user

Retrieves all draft Bhaav books based on the provided date.

**Endpoint:** `GET /draft/by-date`

**Request Example:**

```http
GET /api/v1/mill-mitra/sauda/draft/by-date?request-date=2025-12-01
```

**Response Example:**

```json 

```

---

### 5. Get all draft bhaav books by Date of all users

Retrieves all draft Bhaav books based on the provided date.

**Endpoint:** `GET /requested-draft/by-date`

**Request Example:**

```http
GET /api/v1/mill-mitra/sauda/draft/by-date?request-date=2025-12-01
```

**Response Example:**

```json 

```
---

### 6.Todays Bhaav Generate

Creates a new Bhaav book.

**Endpoint:** `PUT /api/v1/mill-mitra/sauda/create`

**Query Parameters:**

```json

```
**Request Example:**

```json
{
	"price": 5000.00,
	"trucks": "30",
	"expectedDeliveryDate": "2024-12-25T00:00:00.000",
	"state": 1,
	"requestType": "INDIVIDUAL",
  "brokerIds": [
  
  ]
}
```
**Response Example:**

```json

```
---

### 7.Get all bhaav books with pagination

Retrieves all Bhaav books with pagination based on the provided data.

**Endpoint:** `GET /get`

```http
GET /api/v1/mill-mitra/sauda/get?page=0&size=10

```

**Response Example:**

```json

```

### 8. Get all bhaav books based on the provided date.

Retrieves all Bhaav books based on the provided date.

**Endpoint:** `GET /get-by-date`

```http
GET /api/v1/mill-mitra/sauda/get-by-date?request-date=2025-12-01

```

**Response Example:**

```json

```