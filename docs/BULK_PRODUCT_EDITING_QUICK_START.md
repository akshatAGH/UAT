# Bulk Product Editing - Quick Start

**Feature:** Edit header + create/update multiple products in ONE request

---

## The Payload

```json
{
  "brokerId": 12,
  "regionId": 5,
  "expectedDeliveryDate": "2026-05-20T00:00:00.000",
  "products": [
    {
      "id": null,
      "productId": 101,
      "quantityPerBag": 50,
      "productUnitPrice": 2450,
      "freightAmount": 120
    },
    {
      "id": 88,
      "productId": 102,
      "quantityPerUnit": 25.5
    }
  ]
}
```

**Object 1** (id: null)
- `productId` required → creates new line
- Auto-calculates other product quantity
- Example: 50 bags → calculates quintals

**Object 2** (id: 88)
- Updates existing line with id 88
- Partial update: only provided fields change
- Example: qty set to 25.5 unit (quintals)

---

## Endpoints

**Direct Sauda v1:**
```
PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit
```

**Open Sauda v2:**
```
PUT /api/v2/mill-mitra/features/open-sauda/{id}/edit
```

---

## Rules

| Rule | Details |
|------|---------|
| **Guard** | Status must = SCHEDULED (403 if not) |
| **Create** | id: null + productId required |
| **Update** | id: <number> + partial fields OK |
| **Quantity** | BAG ↔ QUINTAL auto-converted |
| **Price** | Fetched from Ex-Mill if not provided |
| **Freight** | EX_MILL = 0; FOR = region rate |
| **Mix** | Single call can create + update |

---

## Examples

### Create 1 Product
```json
{
  "products": [
    {
      "id": null,
      "productId": 101,
      "quantityPerBag": 50
    }
  ]
}
```

### Update 1 Product
```json
{
  "products": [
    {
      "id": 88,
      "quantityPerBag": 120
    }
  ]
}
```

### Create + Update
```json
{
  "products": [
    { "id": null, "productId": 101, "quantityPerBag": 50 },
    { "id": 88, "productId": 102, "quantityPerUnit": 25.5 }
  ]
}
```

### Update + Edit Header
```json
{
  "brokerId": 12,
  "deliveryType": "FOR",
  "products": [
    { "id": 88, "quantityPerBag": 120 }
  ]
}
```

---

## Errors

| Code | Cause | Solution |
|------|-------|----------|
| 403 | Status ≠ SCHEDULED | Try different sauda |
| 400 | productId missing | Add productId to create object |
| 404 | Unknown product id | Verify id exists |

---

## Vs. Individual Endpoints

### Before (3 calls)
```bash
POST .../products/add          # Create 1
POST .../products/add          # Create 2
PUT .../products/88/edit       # Update 1
```

### Now (1 call)
```bash
PUT .../edit
  products: [
    { id: null, ... },  # Create 1
    { id: null, ... },  # Create 2
    { id: 88, ... }     # Update 1
  ]
```

---

## Field Reference

### Always Optional
- `quantityPerBag`
- `quantityPerUnit`
- `productUnitPrice`
- `freightAmount`
- `additionalAmount`

### Required on Create
- `id: null`
- `productId`

### Required on Update
- `id: <number>`

---

**Status:** Production Ready
**Version:** 1.0
**Updated:** May 17, 2026


