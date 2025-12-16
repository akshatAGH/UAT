# Broker Party and Segmentation API

API for managing favorite and general broker party records, including their segmentation details within the Mill-Mitra system.

## Base URL

```
/api/v1/mill-mitra/broker-party
```

---

## Endpoints

### 1. Get all favorite broker parties

Retrieves a list of all broker parties marked as favorites. The list can be optionally filtered by state.

**Endpoint:** `GET /get-All-favourite`

**Query Parameters:**

| Parameter | Type   | Required | Description                            |
|:----------|:-------|:---------|:---------------------------------------|
| state     | String | No       | Filter favorite records by state name. |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker-party/get-All-favourite"
```

GET /api/v1/mill-mitra/broker-party/get-All-favourite?state=Punjab

**Response Example (passing state):**

```json
{
  "status": 200,
  "data": {
    "broker": [
      {
        "id": 4,
        "createdAt": "2024-12-27T14:19:49.332",
        "updatedAt": "2025-02-11T15:14:22.340",
        "createdBy": 1,
        "updatedBy": 2,
        "associatedMillIds": [
          2
        ],
        "name": "BHAGWAN BAABU",
        "nameHindi": "भगवान बाबू",
        "address": "Chandauli",
        "addressHindi": "चंदौली",
        "contactNumber": "9905109987",
        "profileImage": "http://74.225.148.84:8080/media/broker.jpeg",
        "whatsappNumber": "9905109987",
        "state": "3",
        "stateHindi": null,
        "smsSent": false,
        "productSaudaResponses": null,
        "segments": [],
        "totalSauda": 3,
        "totalPrice": 2938000,
        "tallyBrokerCode": null,
        "associatedState": null,
        "associatedStateName": null,
        "associatedRegion": null,
        "associatedRegionName": null,
        "associatedPriceMillForSales": null,
        "associatedPriceMillForPurchase": null,
        "associatedPriceMill": null,
        "block": false,
        "languagePreference": null,
        "favourite": true
      }
    ],
    "segmentation": {
      "partySegmentationList": [],
      "brokerSegmentationList": []
    },
    "party": [
      {
        "id": 12,
        "createdAt": "2024-12-30T12:58:37.166",
        "updatedAt": "2025-05-06T16:35:02.985",
        "createdBy": 1,
        "updatedBy": 17,
        "associatedMillIds": [
          2
        ],
        "name": "Mukul Yadav",
        "nameHindi": "मुकुल यादव",
        "address": "Delhi",
        "addressHindi": "दिल्ली",
        "contactNumber": "918510861904",
        "profileImage": "http://74.225.148.84:8080/media/party.jpeg",
        "whatsappNumber": "918510861904",
        "state": "6",
        "stateHindi": null,
        "smsSent": false,
        "brokers": [],
        "segments": [],
        "totalSauda": 0,
        "totalPrice": 0,
        "tallyPartyLedger": "ABHAY TRADERS  - KAIMUR",
        "tallyPartyState": "Bihar",
        "associatedState": null,
        "associatedStateName": null,
        "associatedPriceMillForPurchase": null,
        "associatedPriceMill": null,
        "block": false,
        "languagePreference": null,
        "panNumber": null,
        "tdsPercentage": 0.0,
        "accountName": null,
        "accountNumber": null,
        "ifscCode": null,
        "bankName": null,
        "bankBranch": null,
        "bankAddress": null,
        "favourite": true
      }
    ]
  },
  "message": "Operation completed successfully."
}
```

### 2. Get all broker parties

Retrieves a list of all broker parties. The list can be optionally filtered by state.

**Endpoint:** `GET /get-All`

**Query Parameters:**

| Parameter | Type   | Required | Description                           |
|:----------|:-------|:---------|:--------------------------------------|
| state     | String | No       | Filter records by state name.         |

**Request Example:**

```http
GET /api/v1/mill-mitra/broker-party/get-All"
```

GET /api/v1/mill-mitra/broker-party/get-All?state=Punjab

**Response Example (passing state):**

```json
{
  "status": 200,
  "data": {
    "broker": [
      {
        "id": 4,
        "createdAt": "2024-12-27T14:19:49.332",
        "updatedAt": "2025-02-11T15:14:22.340",
        "createdBy": 1,
        "updatedBy": 2,
        "associatedMillIds": [
          2
        ],
        "name": "BHAGWAN BAABU",
        "nameHindi": "भगवान बाबू",
        "address": "Chandauli",
        "addressHindi": "चंदौली",
        "contactNumber": "9905109987",
        "profileImage": "http://74.225.148.84:8080/media/broker.jpeg",
        "whatsappNumber": "9905109987",
        "state": "3",
        "stateHindi": null,
        "smsSent": false,
        "productSaudaResponses": null,
        "segments": [],
        "totalSauda": 3,
        "totalPrice": 2938000,
        "tallyBrokerCode": null,
        "associatedState": null,
        "associatedStateName": null,
        "associatedRegion": null,
        "associatedRegionName": null,
        "associatedPriceMillForSales": null,
        "associatedPriceMillForPurchase": null,
        "associatedPriceMill": null,
        "block": false,
        "languagePreference": null,
        "favourite": true
      }
    ],
    "segmentation": {
      "partySegmentationList": [],
      "brokerSegmentationList": []
    },
    "party": [
      {
        "id": 12,
        "createdAt": "2024-12-30T12:58:37.166",
        "updatedAt": "2025-05-06T16:35:02.985",
        "createdBy": 1,
        "updatedBy": 17,
        "associatedMillIds": [
          2
        ],
        "name": "Mukul Yadav",
        "nameHindi": "मुकुल यादव",
        "address": "Delhi",
        "addressHindi": "दिल्ली",
        "contactNumber": "918510861904",
        "profileImage": "http://74.225.148.84:8080/media/party.jpeg",
        "whatsappNumber": "918510861904",
        "state": "6",
        "stateHindi": null,
        "smsSent": false,
        "brokers": [],
        "segments": [],
        "totalSauda": 0,
        "totalPrice": 0,
        "tallyPartyLedger": "ABHAY TRADERS  - KAIMUR",
        "tallyPartyState": "Bihar",
        "associatedState": null,
        "associatedStateName": null,
        "associatedPriceMillForPurchase": null,
        "associatedPriceMill": null,
        "block": false,
        "languagePreference": null,
        "panNumber": null,
        "tdsPercentage": 0.0,
        "accountName": null,
        "accountNumber": null,
        "ifscCode": null,
        "bankName": null,
        "bankBranch": null,
        "bankAddress": null,
        "favourite": true
      }
    ]
  },
  "message": "Operation completed successfully."
}
```
