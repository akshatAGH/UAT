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

