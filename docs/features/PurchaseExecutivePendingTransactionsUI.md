# Purchase Executive Pending Transactions UI API

## Endpoint

`GET /api/v1/mill-mitra/sauda/purchase-executive/pending-transactions-ui`

## Query Params

- `from-date` (optional): `yyyy-MM-dd'T'HH:mm:ss.SSS`
- `to-date` (optional): `yyyy-MM-dd'T'HH:mm:ss.SSS`

If both dates are omitted, the API follows existing `saudaReport` behavior (today window).

## Purpose

Returns a separate UI-focused transaction list for Purchase Executive with:

- deal name (`saudaId`)
- truck details (total and delivered)
- remaining truck balance
- remaining quantity in tonnage

## Response Shape

```json
{
  "status": 200,
  "message": "Success",
  "data": [
    {
      "saudaBookId": 1024,
      "dealName": "S-ABC-101",
      "saudaId": "S-ABC-101",
      "totalTruck": 10,
      "deliveredTruck": 7,
      "remainingTruckBalance": 3,
      "totalQuantityTonnage": 240.00,
      "deliveredQuantityTonnage": 168.50,
      "remainingQuantityTonnage": 71.50,
      "transactionDetails": {
        "id": 1024,
        "saudaId": "S-ABC-101"
      }
    }
  ]
}
```

## Notes

- `deliveredQuantityTonnage` is aggregated from `InboundDetails.finalWeight` for the same `saudaBookId`.
- `remainingQuantityTonnage` is clamped at `0` to avoid negative values.
- `remainingTruckBalance` is clamped at `0` to avoid negative values.

## Edit Deal API

`PUT /api/v1/mill-mitra/sauda/deal/edit`

This single endpoint can be called from both:

- Purchase Transaction view
- Deal view

### Editable sections

- Deal information: `dealPrice`, `truckCount`, `quantity`, `expectedDeliveryDate`
- Negotiation details: `negotiatedPrice`, `negotiatedTruckCount`
- Deal terms: `saudaTerm`

### Request sample

```json
{
  "saudaBookId": 1024,
  "dealPrice": 2701,
  "truckCount": 12,
  "quantity": 255.75,
  "expectedDeliveryDate": "2026-04-18T00:00:00.000",
  "negotiatedPrice": 2696,
  "negotiatedTruckCount": 11,
  "saudaTerm": {
    "weightment": "GROSS",
    "finalWeightment": "MILL_WEIGHT",
    "paymentTerm": "SEVEN_DAYS",
    "packing": "JUTE_BAGS",
    "freight": "FOR",
    "saudaRetention": 0
  }
}
```

### Business rule

- If sauda status is `CLOSED`, update is blocked and the API returns a validation error.

