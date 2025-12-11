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