# Bulk Product Editing Feature - Update

**Date:** May 17, 2026
**Status:** New Feature Added

---

## What's New

The Edit Header endpoints now support **bulk product operations** in a single request via an optional `products` array.

### Previous Way (Granular)
```
PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/add
PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/88/edit
PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/101/remove
```
→ 3 separate API calls

### New Way (Bulk)
```
PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit
Body: {
  "brokerId": 12,
  "products": [
    { "id": null, "productId": 101, ... },    // Create
    { "id": 88, "productId": 102, ... }      // Update
  ]
}
```
→ 1 combined call + header corrections

---

## Request Shape

### Overall Structure
```json
{
  "brokerId": 12,
  "customerId": null,
  "contactName": "John",
  "mobileNumber": "+919876543210",
  "supplierName": "Supplier",
  "stateId": 1,
  "regionId": 5,
  "address": "123 Street",
  "deliveryType": "FOR",
  "purchaseOrderNumber": "PO-2605-001",
  "purchaseOrderDate": "2026-05-17T10:00:00",
  "expectedDeliveryDate": "2026-05-22T00:00:00",
  "saudaExpiry": "2026-06-16T00:00:00",
  "billingAmount": 50000.00,
  "freightAmount": 5000.00,
  "additionalAmount": 1000.00,
  "discount": 0.00,
  "discountUnit": "Percentage",
  "gst": 5000.00,
  "totalAmount": 61000.00,
  "products": [
    { /* Product Create */ },
    { /* Product Update */ }
  ]
}
```

### Product Object (Create)
```json
{
  "id": null,
  "productId": 101,
  "quantityPerBag": 50,
  "quantityPerUnit": null,
  "productUnitPrice": 2450,
  "freightAmount": 120,
  "additionalAmount": 0
}
```

**Required:**
- `id: null` (signals creation)
- `productId` (must exist) → 400 if missing: `SalesSaudaHelper.sauda.product.productId.required.message`

**Optional (with defaults):**
- `quantityPerBag` or `quantityPerUnit` (one required for quantity)
- `productUnitPrice` → fetched from ExMillPrice if omitted
- `freightAmount` → set to 0 if EX_MILL delivery; uses region freight otherwise
- `additionalAmount` → defaults to 0 if omitted

### Product Object (Update)
```json
{
  "id": 88,
  "productId": 102,
  "quantityPerUnit": 25.5,
  "productUnitPrice": 2500
}
```

**Required:**
- `id: <number>` (existing product line ID) → 404 if not found

**Optional (partial update):**
- `productId` → can switch product (ProductBagMapping change)
- `quantityPerBag` or `quantityPerUnit` → both auto-calculated if provided
- `productUnitPrice` → keeps existing if omitted
- `freightAmount` → keeps existing if omitted
- `additionalAmount` → keeps existing if omitted

---

## Behavior & Rules

### Creation (id = null)

1. **Validation:**
   - `productId` required (400 if missing)
   - ProductBagMapping must exist for productId (implicit validation)

2. **Quantity Conversion:**
   - If `quantityPerBag` provided → auto-calculate `quantityPerUnit` (quintals)
   - If `quantityPerUnit` provided → auto-calculate `quantityPerBag`
   - Using: ProductBagMapping.bagWeight & ProductBagMapping.noPerUnit

3. **Pricing Defaults:**
   - `productUnitPrice`: Fetch from ExMillPrice if null
   - `freightAmount`:
     - EX_MILL delivery → 0
     - FOR delivery → fetch from Freight table by region
   - `additionalAmount`: Default 0 if null

4. **Type Setting:**
   - If `quantityPerBag` provided → type = "BAG"
   - If `quantityPerUnit` provided → type = "QUINTAL"

### Update (id = <number>)

1. **Lookup:**
   - Find DirectSaudaProduct by ID and parent PurchaseOrderInformation
   - 404 "Sauda product item not found" if not found

2. **Partial Application:**
   - Only non-null fields update
   - Omitted fields retain existing database values

3. **Product Switching:**
   - `productId` can change (re-resolve bag/weight ratios)
   - New quantity auto-calculated if switching product with different mapping

4. **Quantity Logic:**
   - If `quantityPerBag` provided → auto-calc quintals, set type="BAG"
   - If `quantityPerUnit` provided → auto-calc bags, set type="QUINTAL"
   - If no quantity provided → keep existing values

---

## Endpoints Affected

### Direct Sauda v1

**Endpoint:** `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit`

**Now supports:**
- Header-only edits (no `products` array) ← existing behavior
- Header + bulk product edits (with `products` array) ← **NEW**
- Mixed creates & updates in single call

**Separate endpoints still available:**
- `POST /{id}/products/add` — individual product add
- `PUT /{id}/products/{itemId}/edit` — individual product edit
- `PUT /{id}/products/{itemId}/remove` — individual product remove

### Open Sauda v2

**Endpoint:** `PUT /api/v2/mill-mitra/features/open-sauda/{id}/edit`

**Same capabilities as Direct Sauda:**
- Header-only edits
- Header + bulk product edits
- Mixed creates & updates

---

## Error Scenarios

### 1. Guard (Status ≠ SCHEDULED)
```http
HTTP 403 Forbidden

{
  "status": 403,
  "message": "This sauda cannot be edited. Only SCHEDULED deals accept corrections.",
  "data": null
}
```

### 2. Missing productId on Create
```http
HTTP 400 Bad Request

{
  "status": 400,
  "message": "Product ID is required to create a new product line.",
  "data": null
}
```
**Message Key:** `SalesSaudaHelper.sauda.product.productId.required.message`

### 3. Unknown Product ID on Update
```http
HTTP 404 Not Found

{
  "status": 404,
  "message": "Sauda product item not found.",
  "data": null
}
```

### 4. Invalid ProductBagMapping (Create)
Implicit validation—if productId doesn't map to valid product, endpoint fails gracefully

---

## Examples

### Example 1: Create One Product + Update Another

**Request:**
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/edit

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
      "freightAmount": 120,
      "additionalAmount": 0
    },
    {
      "id": 88,
      "productId": 102,
      "quantityPerUnit": 25.5,
      "productUnitPrice": 2500
    }
  ]
}
```

**Response (200 OK):**
```json
{
  "status": 200,
  "message": "success",
  "data": {
    "id": 1001,
    "brokerId": 12,
    "regionId": 5,
    "expectedDeliveryDate": "2026-05-20T23:59:59",
    "product": [
      {
        "id": 101,  // Newly created
        "productId": 101,
        "productQuantityPerBag": 50,
        "productQuantityPerQuintal": 1.67,  // Auto-calculated
        "unitPricePerQuintal": 2450,
        "type": "BAG"
      },
      {
        "id": 88,   // Updated
        "productId": 102,
        "productQuantityPerQuintal": 25.5,
        "productQuantityPerBag": 765.0,     // Auto-calculated
        "unitPricePerQuintal": 2500,
        "type": "QUINTAL"
      }
    ]
  }
}
```

### Example 2: Multiple Create Operations

```json
{
  "regionId": 6,
  "products": [
    {
      "id": null,
      "productId": 101,
      "quantityPerBag": 100,
      "productUnitPrice": 2400
    },
    {
      "id": null,
      "productId": 102,
      "quantityPerBag": 75,
      "productUnitPrice": 2450
    },
    {
      "id": null,
      "productId": 103,
      "quantityPerUnit": 50.0,
      "productUnitPrice": 2500
    }
  ]
}
```
→ 3 new product lines created in one call

### Example 3: Partial Update (Some Fields Omitted)

```json
{
  "products": [
    {
      "id": 88,
      "quantityPerBag": 120,
      "freightAmount": 250
    }
  ]
}
```

**Effect:**
- Product ID 88 quantity set to 120 bags
- Freight updated to 250
- ALL other fields (price, additional amount, etc.) keep existing values

---

## Implementation Logic

**Location:** `SalesSaudaHelper.applyProductListEdits()`

**Pseudocode:**
```
function applyProductListEdits(products array, purchaseOrderInformation poi) {
  for each product in products {
    if product.id == null {
      // CREATE
      validate product.productId exists → 400 if not
      fetch ProductBagMapping for productId
      resolve quantity conversions
      apply pricing defaults (Ex-Mill, freight, etc.)
      save new DirectSaudaProduct
    } else {
      // UPDATE
      find DirectSaudaProduct by id → 404 if not found
      apply partial update (non-null fields only)
      if productId changed:
        re-fetch ProductBagMapping
        recalculate quantity conversions
      save updated DirectSaudaProduct
    }
  }
}
```

---

## Migration Guide

### For Existing Clients (No Breaking Changes)

**Old code still works:**
```
POST /api/v1/mill-mitra/dispatch/purchase-order/1001/products/add
```

**New option (same endpoint, same path):**
```
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/edit
  + products array
```

### Gradual Migration Path

1. **Phase 1:** Keep using individual endpoints (no change needed)
2. **Phase 2:** For bulk edits, switch to new `products` array in header edit
3. **Phase 3:** Optimize UI to combine header + product edits in one call

**No forced migration; both methods supported indefinitely.**

---

## Testing Checklist

- [ ] Create product with id: null → 200 OK, new line created
- [ ] Update product with id: <number> → 200 OK, line updated
- [ ] Mix creates & updates → 200 OK, both applied
- [ ] Partial update (omitted fields) → verify existing values kept
- [ ] Product ID validation on create → 400 if missing
- [ ] Unknown ID on update → 404
- [ ] Guard test: status ≠ SCHEDULED → 403
- [ ] Quantity auto-conversion BAG ↔ QUINTAL
- [ ] Pricing defaults (Ex-Mill, freight)
- [ ] EX_MILL delivery sets freight to 0
- [ ] Test both Direct (v1) and Open (v2) Sauda endpoints

---

## Message Keys (i18n)

| Key | Usage | File |
|-----|-------|------|
| `SalesSaudaHelper.sauda.edit.notAllowed.message` | Guard failure (status ≠ SCHEDULED) | messages.properties / messages_hi.properties |
| `SalesSaudaHelper.sauda.product.productId.required.message` | Missing productId on create | messages.properties / messages_hi.properties |

---

## Performance Notes

- **1 bulk edit** = N separate calls optimized into 1
- Single transaction for all products
- Reduced network round-trips for clients
- Same DB query count per product, but batched within one request

---

## Backward Compatibility

✅ **Fully backward compatible**
- Existing header-only edit requests work unchanged
- Individual product endpoints (add/edit/remove) remain functional
- No breaking changes to request/response formats
- `products` array is optional

---

**Version:** 2.0
**Updated:** May 17, 2026
**Status:** Production Ready


