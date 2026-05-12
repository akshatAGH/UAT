# Sauda + Challan Feature Updates (11-05-2026)

This document maps requested items to backend implementation and frontend action.

## Headers for cURL examples

```bash
-H "Authorization: Bearer <JWT_TOKEN>"
-H "Process_language: en"
-H "Content-Type: application/json"
```

---

## 1) Sauda Book: clearly show total quantity in Quintal (Qtl.)

- **Backend status:** Implemented
- **What was added:** Outstanding-related responses now carry explicit quintal summary fields:
    - `totalQuantityInQuintals`
    - `dispatchedQuantityInQuintals`
    - `balanceQuantityInQuintals`
- **Frontend change required:** **Yes** (show these fields in Sauda Book list/detail)

### cURL (pending/open sauda list)

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/dispatch/get-pending-sauda?requestDate=2026-05-11T00:00:00&page=0&size=20" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

---

## 2) Open Sauda Book: challan should focus on dispatched/balance quantity

- **Backend status:** Implemented (data support)
- **What was added:** Challan response now includes:
    - `dispatchedQuantityInQuintals`
    - `balanceQuantityInQuintals`
- **Frontend change required:** **Yes** (hide non-essential product details and show quantity-status summary)

### cURL (get one challan)

```bash
curl -X GET "http://localhost:8080/api/v2/mill-mitra/challan/123" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

---

## 3) Edit/correction option for Direct/Open Sauda and Challan

- **Backend status:** Implemented
- **Frontend change required:** **Yes** (add Edit actions and forms)

### 3A) Edit Sauda line item

**Endpoint:** `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{saudaItemId}/edit`

```bash
curl -X PUT "http://localhost:8080/api/v1/mill-mitra/dispatch/purchase-order/101/products/555/edit" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en" \
  -H "Content-Type: application/json" \
  -d '{
    "quantityPerUnit": 120.0,
    "unitPricePerQuintal": 3090.0,
    "freightAmount": 0,
    "additionalAmount": 0
  }'
```

### 3B) Edit Challan item

**Endpoint:** `PUT /api/v2/mill-mitra/challan/{challanId}/items/{itemId}`

```bash
curl -X PUT "http://localhost:8080/api/v2/mill-mitra/challan/123/items/890" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "quantityToDispatchInBags": 64,
    "unitPrice": 1540.50
  }'
```

---

## 4) Remove/cancel any product directly (not only last item)

- **Backend status:** Implemented
- **Frontend change required:** **Yes** (add per-row remove action)

### 4A) Remove Sauda item by ID

**Endpoint:** `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{saudaItemId}/remove`

```bash
curl -X PUT "http://localhost:8080/api/v1/mill-mitra/dispatch/purchase-order/101/products/555/remove" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 4B) Remove Challan item by ID

**Endpoint:** `PUT /api/v2/mill-mitra/challan/{challanId}/items/{itemId}/remove`

```bash
curl -X PUT "http://localhost:8080/api/v2/mill-mitra/challan/123/items/890/remove" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

---

## 5) Delivery Challan: show only Bag quantity

- **Backend status:** Implemented with API option
- **What was added:** query param `bagOnly=true` on challan fetch APIs
- **Frontend change required:** **Yes** (call with `bagOnly=true` in Delivery Challan screen)

### cURL (single challan bag-only)

```bash
curl -X GET "http://localhost:8080/api/v2/mill-mitra/challan/123?bagOnly=true" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### cURL (challan list bag-only)

```bash
curl -X GET "http://localhost:8080/api/v2/mill-mitra/challan/all?requestDate=2026-05-11T00:00:00&bagOnly=true" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

---

## 6) Open Sauda: show both Quintal and Bag

- **Backend status:** Already supported (and preserved)
- **Frontend change required:** **Yes** (for Open Sauda screens, use default `bagOnly=false` and render both fields)

### cURL

```bash
curl -X GET "http://localhost:8080/api/v2/mill-mitra/challan/123?bagOnly=false" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

---

## 7) Auto reduce stock at dispatch time

- **Backend status:** Implemented
- **What changed:** Dispatch flow now pushes dispatch quantity (quintal) into stock movement (`StockManagementService.updateDispatch`) automatically.
- **Frontend change required:** **No**

### cURL (dispatch create)

```bash
curl -X POST "http://localhost:8080/api/v1/mill-mitra/dispatchDeliveryService/create" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en" \
  -H "Content-Type: application/json" \
  -d '{
    "dispatchType": "CREDIT",
    "productSaudaResponseId": 77,
    "deliveryType": "EX_MILL",
    "deliveryLog": [
      {
        "transporterName": "ABC Transport",
        "truckName": "UP32AB1234",
        "dispatchProducts": [
          { "productId": 35, "quantity": 64, "partialDispatch": false }
        ]
      }
    ]
  }'
```

---

## 8) Dispatch status not reflecting in app (blocking challan movement)

- **Backend status:** Implemented
- **What changed:** During challan-linking, sauda status now syncs with delivery completion:
    - all delivered -> `DISPATCHED`
    - partial -> `SCHEDULED`
- **Frontend change required:** **No** (consume existing status field)

### cURL (manual link if needed)

```bash
curl -X PUT "http://localhost:8080/api/v1/mill-mitra/dispatchDeliveryService/link-challan" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en" \
  -H "Content-Type: application/json" \
  -d '{
    "dispatchId": 2001,
    "challanId": 123
  }'
```

---

## 9) Sauda Outstanding report clarity (Total, Dispatched, Balance)

- **Backend status:** Implemented
- **What changed:** Outstanding payload now explicitly includes booked/dispatched/balance in quintals.
- **Frontend change required:** **Yes** (show these 3 columns/cards in report)

### cURL

```bash
curl -X GET "http://localhost:8080/api/v1/mill-mitra/dispatch/get-pending-sauda?requestDate=2026-05-11T00:00:00&page=0&size=20" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

---

## Quick FE action summary

- **Mandatory FE updates:** #1, #2, #3, #4, #5, #6, #9
- **Backend-only fixes already active:** #7, #8


