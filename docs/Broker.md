# Broker Management API

API for managing brokers, their segments, and language preferences within the Mill-Mitra system. 

## Base URL

```
/api/v1/mill-mitra/broker
```

---

## Endpoints

### 1. Get all brokers list

Retrieves a list of brokers. Supports optional pagination and filtering by state.

**Endpoint:** `GET /get`

**Query Parameters:**

| Parameter | Type     | Required | Description                                  |
|-----------|----------|----------|----------------------------------------------|
| page      | Integer  | No       | The page number for pagination.              |
| size      | Integer  | No       | Page size. If 0, returns all without paging. |
| state     | String   | No       | Filter brokers by state name.                |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker/get?state="Uttrakhand"
```

**Response Example (passing state):**

```json
{
  "status": 200,
  "data": {
    "totalItems": 21,
    "totalPages": 3,
    "Content": [
      {
        "id": 1,
        "createdAt": "2024-12-27T14:16:42.354",
        "updatedAt": "2024-12-30T14:37:03.437",
        "createdBy": 1,
        "updatedBy": 1,
        "name": "SONU SAIYADRAJA",
        "nameHindi": "सोनू सैयदराजा",
        "address": "Saiyadraja",
        "addressHindi": "सैयदराजा",
        "contactNumber": "9415286147",
        "profileImage": "http://74.225.148.84:8080/media/broker.jpeg",
        "whatsappNumber": "9415286147",
        "stateName": {
          "id": 13,
          "createdAt": "2024-12-06T12:23:53.786",
          "updatedAt": "2024-12-06T12:23:53.786",
          "createdBy": 2,
          "updatedBy": 2,
          "stateName": "Uttrakhand",
          "stateNameHindi": "उत्तराखंड"
        },
        "smsSent": false,
        "segments": [],
        "totalSauda": 56,
        "totalPrice": 6142641,
        "block": true,
        "favourite": true
      }
    ],
    "currentPage": 0
  },
  "message": "Success"
}
```

### 2. Get Broker by ID

Retrieves the details of a specific broker using their unique ID.

**Endpoint:** `GET /get-by-id`

**Query Parameters:**

| Parameter | Type | Required | Description             |
|-----------|------|----------|-------------------------|
| id        | Long | Yes      | The unique ID of broker |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker/get-by-id?id=1"
```

**Response Example:**

```json
{
  "status": 200,
  "data": {
    "totalItems": 21,
    "totalPages": 3,
    "Content": [
      {
        "id": 1,
        "createdAt": "2024-12-27T14:16:42.354",
        "updatedAt": "2024-12-30T14:37:03.437",
        "createdBy": 1,
        "updatedBy": 1,
        "name": "SONU SAIYADRAJA",
        "nameHindi": "सोनू सैयदराजा",
        "address": "Saiyadraja",
        "addressHindi": "सैयदराजा",
        "contactNumber": "9415286147",
        "profileImage": "http://74.225.148.84:8080/media/broker.jpeg",
        "whatsappNumber": "9415286147",
        "stateName": {
          "id": 13,
          "createdAt": "2024-12-06T12:23:53.786",
          "updatedAt": "2024-12-06T12:23:53.786",
          "createdBy": 2,
          "updatedBy": 2,
          "stateName": "Uttrakhand",
          "stateNameHindi": "उत्तराखंड"
        },
        "smsSent": false,
        "segments": [],
        "totalSauda": 56,
        "totalPrice": 6142641,
        "block": true,
        "favourite": true
      }
    ],
    "currentPage": 0
  },
  "message": "Success"
}
```

### 3. Create Broker

Creates a new broker record in the system.

**Endpoint:** `GET /create`

**Request Body**

```json
{
  "state": "Bihar",
  "stateHindi": "बिहार",
  "name": "Sunit Mal",
  "address": "Kolkata",
  "nameHindi": "सुनीत मल",
  "contactNumber": "8172089782",
  "isFavourite": true,
  "profileImage": "",
  "whatsappNumber": "8172089782",
  "tallyBrokerCode": "P1",
  "associatedState": 1,
  "associatedPriceMillForPurchase": 1
}
```

**Query Parameters:**

| Parameter                        | Type    | Required | Description                                |
|----------------------------------|---------|----------|--------------------------------------------|
| state                            | String  | Yes      | State associated with broker.              |
| stateHindi                       | String  | No       | State name in hindi.                       |
| name                             | String  | Yes      | The primary display name.                  |
| address                          | String  | No       | The primary address of the broker.         |
| nameHindi                        | String  | No       | Broker name in hindi.                      |
| contactNumber                    | String  | No       | Broker contact number.                     |
| isFavourite                      | Boolean | No       | Is this a favourite broker?                |
| profileImage                     | String  | No       | Broker profile image url.                  |
| whatsappNumber                   | String  | Yes      | Broker valid WhatsApp contact number.      |
| tallyBrokerCode                  | String  | No       | Tally broker code.                         |
| associatedState                  | Int     | No       | No. of associated states with broker.      |
| associatedPriceMillForPurchase   | Int     | No       | The primary display name.                  |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker/create"
```
**Response Example:**

```json
{
  "status": 201,
  "data": {
    "id": 84,
    "createdAt": "2025-12-11T12:50:44.195",
    "updatedAt": "2025-12-11T12:50:44.195",
    "createdBy": 51,
    "updatedBy": 51,
    "associatedMillIds": [
      2
    ],
    "name": "Sunit Mal",
    "nameHindi": "सुनीत मल",
    "address": "Kolkata",
    "addressHindi": null,
    "contactNumber": "8172089782",
    "profileImage": "http://74.225.148.84:8080/media/broker.jpeg",
    "whatsappNumber": "8172089782",
    "state": "Bihar",
    "stateHindi": "बिहार",
    "smsSent": false,
    "productSaudaResponses": null,
    "segments": null,
    "totalSauda": 0,
    "totalPrice": 0,
    "tallyBrokerCode": "P1",
    "associatedState": 1,
    "associatedStateName": {
      "id": 1,
      "createdAt": "2024-12-09T14:47:42.303",
      "updatedAt": "2024-12-09T14:47:42.303",
      "createdBy": 2,
      "updatedBy": 2,
      "associatedMillIds": [
        2
      ],
      "stateName": "Bihar",
      "stateNameHindi": "बिहार"
    },
    "associatedRegion": null,
    "associatedRegionName": null,
    "associatedPriceMillForSales": null,
    "associatedPriceMillForPurchase": 1,
    "associatedPriceMill": {
      "id": 1,
      "createdAt": "2024-12-12T14:45:42.480",
      "updatedAt": "2025-02-22T11:15:53.988",
      "createdBy": 1,
      "updatedBy": 17,
      "associatedMillIds": [
        2
      ],
      "millName": "Mill A, Andheri",
      "millNameHindi": "मिल ए",
      "millAddress": "Andheri",
      "millAddressHindi": "अंधेरी",
      "millCity": "Andheri",
      "millCityHindi": "अंधेरी",
      "state": {
        "id": 2,
        "createdAt": "2024-12-06T12:16:47.093",
        "updatedAt": "2025-04-04T17:45:32.300",
        "createdBy": 2,
        "updatedBy": 47,
        "associatedMillIds": [
          2
        ],
        "stateName": "Chattisgarh",
        "stateNameHindi": "छत्तीसगढ़"
      },
      "totalProductionLine": 0
    },
    "block": false,
    "languagePreference": "en",
    "favourite": false
  },
  "message": "Operation completed successfully."
}
```

### 4. Update Broker

Updates the details of an existing broker.

**Endpoint:** `GET /update`

**Request Body**

```json
{
  "id": "1",
  "state": "Bihar",
  "stateHindi": "बिहार",
  "name": "Sunit Mal",
  "address": "Kolkata",
  "nameHindi": "सुनीत मल",
  "contactNumber": "8172089782",
  "isFavourite": true,
  "profileImage": "",
  "whatsappNumber": "8172089782",
  "tallyBrokerCode": "P1",
  "associatedState": 1,
  "associatedPriceMillForPurchase": 1
}
```

**Query Parameters:**

| Parameter                      | Type    | Required | Description                           |
|--------------------------------|---------|----------|---------------------------------------|
| id                             | String  | Yes      | Broker id.                            |
| state                          | String  | Yes      | State associated with broker.         |
| stateHindi                     | String  | No       | State name in hindi.                  |
| name                           | String  | Yes      | The primary display name.             |
| address                        | String  | No       | The primary address of the broker.    |
| nameHindi                      | String  | No       | Broker name in hindi.                 |
| contactNumber                  | String  | No       | Broker contact number.                |
| isFavourite                    | Boolean | No       | Is this a favourite broker?           |
| profileImage                   | String  | No       | Broker profile image url.             |
| whatsappNumber                 | String  | Yes      | Broker valid WhatsApp contact number. |
| tallyBrokerCode                | String  | No       | Tally broker code.                    |
| associatedState                | Int     | No       | No. of associated states with broker. |
| associatedPriceMillForPurchase | Int     | No       | The primary display name.             |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker/create"
```
**Response Example:**

```json
{
  "status": 200,
  "data": {
    "id": 1,
    "createdAt": "2024-12-27T14:16:42.354",
    "updatedAt": "2025-02-26T15:36:58.288",
    "createdBy": 1,
    "updatedBy": 1,
    "associatedMillIds": [
      2
    ],
    "name": "Vaibhav Sharma",
    "nameHindi": "वैभव शर्मा",
    "address": "Saiyadraja",
    "addressHindi": "सैयदराजा",
    "contactNumber": "7946135280",
    "profileImage": "http://74.225.148.84:8080/img/get/c6973043-0f39-4953-a157-492b13075d8a-1736344078536.png",
    "whatsappNumber": "7946135280",
    "state": "Bihar",
    "stateHindi": "बिहार",
    "smsSent": false,
    "productSaudaResponses": null,
    "segments": null,
    "totalSauda": 1,
    "totalPrice": 46000,
    "tallyBrokerCode": "P2",
    "associatedState": 1,
    "associatedStateName": {
      "id": 1,
      "createdAt": "2024-12-09T14:47:42.303",
      "updatedAt": "2024-12-09T14:47:42.303",
      "createdBy": 2,
      "updatedBy": 2,
      "associatedMillIds": [
        2
      ],
      "stateName": "Bihar",
      "stateNameHindi": "बिहार"
    },
    "associatedRegion": null,
    "associatedRegionName": null,
    "associatedPriceMillForSales": null,
    "associatedPriceMillForPurchase": 1,
    "associatedPriceMill": {
      "id": 1,
      "createdAt": "2024-12-12T14:45:42.480",
      "updatedAt": "2025-02-22T11:15:53.988",
      "createdBy": 1,
      "updatedBy": 17,
      "associatedMillIds": [
        2
      ],
      "millName": "Mill A, Andheri",
      "millNameHindi": "मिल ए",
      "millAddress": "Andheri",
      "millAddressHindi": "अंधेरी",
      "millCity": "Andheri",
      "millCityHindi": "अंधेरी",
      "state": {
        "id": 2,
        "createdAt": "2024-12-06T12:16:47.093",
        "updatedAt": "2025-04-04T17:45:32.300",
        "createdBy": 2,
        "updatedBy": 47,
        "associatedMillIds": [
          2
        ],
        "stateName": "Chattisgarh",
        "stateNameHindi": "छत्तीसगढ़"
      },
      "totalProductionLine": 0
    },
    "block": false,
    "languagePreference": null,
    "favourite": true
  },
  "message": "Operation completed successfully."
}
```

### 5. Update Broker Language Preference

Updates broker language preference.

**Endpoint:** `GET /update/language-preference/broker`

**Request Body**

```json
{
  "whatsappNumber": "8172089782",
  "languagePreference": "en"
}
```

**Query Parameters:**

| Parameter                      | Type    | Required | Description                     |
|--------------------------------|---------|----------|---------------------------------|
| whatsappNumber                 | String  | No       | WhatsApp number of broker       |
| languagePreference                | String  | No       | Language preference need update |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker//update/language-preference/broker"
```
**Response Example:**

```json

```

### 6. Update Party Language Preference

Updates language preference.

**Endpoint:** `GET /update/language-preference/party`

**Request Body**

```json
{
  "whatsappNumber": "8172089782",
  "languagePreference": "en"
}
```

**Query Parameters:**

| Parameter                       | Type    | Required | Description                     |
|---------------------------------|---------|----------|---------------------------------|
| whatsappNumber                  | String  | No       | WhatsApp number of party        |
| languagePreference              | String  | No       | Language preference need update |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker//update/language-preference/party"
```
**Response Example:**

```json

```

### 7. Add broker in specific segment

Adds a broker to the specified segments.

**Endpoint:** `GET /add-in-segment`

**Request Body**

```json
{
  "id":"1",
  "segmentIds":[1]
}
```

**Query Parameters:**

| Parameter                      | Type    | Required | Description                           |
|--------------------------------|---------|----------|---------------------------------------|
| id                             | String  | Yes      | Broker id.                            |
| state                          | String  | Yes      | State associated with broker.         |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker//add-in-segment"
```
**Response Example:**

```json
{
  "status": 200,
  "data": {
    "id": 1,
    "createdAt": "2024-12-27T14:16:42.354",
    "updatedAt": "2025-12-11T13:18:55.417",
    "createdBy": 1,
    "updatedBy": 51,
    "associatedMillIds": [
      2
    ],
    "name": "Vaibhav Sharma",
    "nameHindi": "वैभव शर्मा",
    "address": "Saiyadraja",
    "addressHindi": "सैयदराजा",
    "contactNumber": "7946135280",
    "profileImage": "http://74.225.148.84:8080/img/get/c6973043-0f39-4953-a157-492b13075d8a-1736344078536.png",
    "whatsappNumber": "7946135280",
    "state": "Bihar",
    "stateHindi": "बिहार",
    "smsSent": false,
    "productSaudaResponses": null,
    "segments": null,
    "totalSauda": 1,
    "totalPrice": 46000,
    "tallyBrokerCode": "P2",
    "associatedState": 1,
    "associatedStateName": {
      "id": 1,
      "createdAt": "2024-12-09T14:47:42.303",
      "updatedAt": "2024-12-09T14:47:42.303",
      "createdBy": 2,
      "updatedBy": 2,
      "associatedMillIds": [
        2
      ],
      "stateName": "Bihar",
      "stateNameHindi": "बिहार"
    },
    "associatedRegion": null,
    "associatedRegionName": null,
    "associatedPriceMillForSales": null,
    "associatedPriceMillForPurchase": 1,
    "associatedPriceMill": {
      "id": 1,
      "createdAt": "2024-12-12T14:45:42.480",
      "updatedAt": "2025-02-22T11:15:53.988",
      "createdBy": 1,
      "updatedBy": 17,
      "associatedMillIds": [
        2
      ],
      "millName": "Mill A, Andheri",
      "millNameHindi": "मिल ए",
      "millAddress": "Andheri",
      "millAddressHindi": "अंधेरी",
      "millCity": "Andheri",
      "millCityHindi": "अंधेरी",
      "state": {
        "id": 2,
        "createdAt": "2024-12-06T12:16:47.093",
        "updatedAt": "2025-04-04T17:45:32.300",
        "createdBy": 2,
        "updatedBy": 47,
        "associatedMillIds": [
          2
        ],
        "stateName": "Chattisgarh",
        "stateNameHindi": "छत्तीसगढ़"
      },
      "totalProductionLine": 0
    },
    "block": false,
    "languagePreference": null,
    "favourite": true
  },
  "message": "Operation completed successfully."
}
```

### 7. Delete broker

Delete a broker

**Endpoint:** `GET /delete`

**Request Body**

```json
{
  "id":"1",
  "segmentIds":[1]
}
```

**Query Parameters:**

| Parameter                      | Type    | Required | Description                           |
|--------------------------------|---------|----------|---------------------------------------|
| id                             | String  | Yes      | Broker id.                            |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker/delete"
```
**Response Example:**

```json
{
  "status": 200,
  "data": {
    "id": 1,
    "createdAt": "2024-12-27T14:16:42.354",
    "updatedAt": "2025-12-11T13:18:55.417",
    "createdBy": 1,
    "updatedBy": 51,
    "associatedMillIds": [
      2
    ],
    "name": "Vaibhav Sharma",
    "nameHindi": "वैभव शर्मा",
    "address": "Saiyadraja",
    "addressHindi": "सैयदराजा",
    "contactNumber": "7946135280",
    "profileImage": "http://74.225.148.84:8080/img/get/c6973043-0f39-4953-a157-492b13075d8a-1736344078536.png",
    "whatsappNumber": "7946135280",
    "state": "Bihar",
    "stateHindi": "बिहार",
    "smsSent": false,
    "productSaudaResponses": null,
    "segments": null,
    "totalSauda": 1,
    "totalPrice": 46000,
    "tallyBrokerCode": "P2",
    "associatedState": 1,
    "associatedStateName": {
      "id": 1,
      "createdAt": "2024-12-09T14:47:42.303",
      "updatedAt": "2024-12-09T14:47:42.303",
      "createdBy": 2,
      "updatedBy": 2,
      "associatedMillIds": [
        2
      ],
      "stateName": "Bihar",
      "stateNameHindi": "बिहार"
    },
    "associatedRegion": null,
    "associatedRegionName": null,
    "associatedPriceMillForSales": null,
    "associatedPriceMillForPurchase": 1,
    "associatedPriceMill": {
      "id": 1,
      "createdAt": "2024-12-12T14:45:42.480",
      "updatedAt": "2025-02-22T11:15:53.988",
      "createdBy": 1,
      "updatedBy": 17,
      "associatedMillIds": [
        2
      ],
      "millName": "Mill A, Andheri",
      "millNameHindi": "मिल ए",
      "millAddress": "Andheri",
      "millAddressHindi": "अंधेरी",
      "millCity": "Andheri",
      "millCityHindi": "अंधेरी",
      "state": {
        "id": 2,
        "createdAt": "2024-12-06T12:16:47.093",
        "updatedAt": "2025-04-04T17:45:32.300",
        "createdBy": 2,
        "updatedBy": 47,
        "associatedMillIds": [
          2
        ],
        "stateName": "Chattisgarh",
        "stateNameHindi": "छत्तीसगढ़"
      },
      "totalProductionLine": 0
    },
    "block": false,
    "languagePreference": null,
    "favourite": true
  },
  "message": "Operation completed successfully."
}
```