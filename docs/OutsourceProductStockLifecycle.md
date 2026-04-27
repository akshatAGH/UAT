# Outsource Product Stock Lifecycle

## Objective
Maintain outsource stock end-to-end by reusing existing flow:
1. Create purchase order
2. Add delivery (challan) information
3. Update outsource stock from delivered quantity
4. Consume outsource stock during repackaging

No separate module API was introduced for PO or challan creation. Existing endpoints are reused with additive fields only.

## Feature Flag
Controlled by:
- `feature.outsource_stock.lifecycle.enabled`

When `false`:
- Existing PO/challan/repackaging behavior remains unchanged
- No new outsource inward stock posting from challan

When `true`:
- Challan posting updates outsource source stock ledger
- Repackaging source consumption uses the same ledger service

## Data Model Changes

### 1) Direct PO Product Line
File: `src/main/java/com/upheadmanagment/millmitra/entity/sauda/sales/DirectSaudaProduct.java`

Added field:
- `outsourceMainProductId` (Long, optional)

Purpose:
- Links a PO product line to a configured outsource product source.

### 2) PO Request Product Item
File: `src/main/java/com/upheadmanagment/millmitra/dto/request_response/sauda/record/DirectProductRequest.java`

Added field:
- `outsourceMainProductId` (Long, optional)

Purpose:
- Client can tag specific PO line as outsource source.
- Backward compatible: if not sent, existing behavior continues.

### 3) Challan Item Response
File: `src/main/java/com/upheadmanagment/millmitra/dto/request_response/challan/ChallanItemDTO.java`

Added fields:
- `outsourceMainProductId` (Long)
- `outsourceProductName` (String)

Purpose:
- Delivery information now carries source-level visibility for outsource lines.

### 4) Repackaging Transaction Fields
Files:
- `src/main/java/com/upheadmanagment/millmitra/entity/production/Repackaging.java`
- `src/main/java/com/upheadmanagment/millmitra/dto/request_response/production/RepackagingDTO.java`

Added fields:
- `mainProductQuantity` (BigDecimal)
- `repackagedQuantity` (BigDecimal)
- `inventoryAdjustment` (BigDecimal)

Notes:
- `quantity` is still accepted for backward compatibility.
- If `repackagedQuantity` is not sent, `quantity` is used as fallback.
- If `mainProductQuantity` is not sent, fallback uses `quantity`/`repackagedQuantity`.

## Service Logic Changes

### PO Save Paths
Updated in:
- `ProductSaudaService.standardLoanSauda(...)`
- `OpenSaudaService.standardLoanSauda(...)`

Behavior:
- `DirectProductRequest.outsourceMainProductId` is persisted in `DirectSaudaProduct.outsourceMainProductId`.

### Challan Create -> Inward Stock
Updated in:
- `DeliveryChallanService.createChallan(...)`

Behavior when feature enabled:
- For each challan item, fetch linked `DirectSaudaProduct`.
- If `outsourceMainProductId` exists, delivered bag quantity is posted as inward stock (`production` bucket) in source stock ledger.

### Repackaging -> Source Stock Consumption
Updated in:
- `RepackagingService`

Behavior:
- Source stock deduction now goes through shared service `OutsourceProductStockService`.
- Repackaging create/update/delete reversals all apply to same source ledger (`dispatch` bucket as source consumption).
- `inventoryAdjustment` is also posted to source ledger `adjustment` bucket.

## New Shared Service
File: `src/main/java/com/upheadmanagment/millmitra/service/inventory/OutsourceProductStockService.java`

Provides:
- `updatePurchaseInward(...)`
- `updateRepackagingConsumption(...)`
- current/history read helpers for outsource source stock
- day-wise opening carry-forward logic for source ledger

Uses existing table/entity:
- `RepackagingSourceStockStatement`

So no additional stock table was created.

## APIs

## Existing APIs Reused (No Break)

### 1) Create/Update PO (Sales Sauda)
Use existing endpoint(s) already used by app.
In `productRequests[]`, optional field can now be sent:

```json
{
  "id": 123,
  "outsourceMainProductId": 45,
  "quantityPerBag": 200,
  "productUnitPrice": 2450,
  "freightAmount": 0,
  "additionalAmount": 0
}
```

If `outsourceMainProductId` is omitted, logic remains same as before.

### 2) Create Challan
Use existing:
- `POST /api/v2/mill-mitra/challan`

Behavior added:
- If challan item maps to PO line having `outsourceMainProductId`, inward stock is posted automatically.

### 3) Repackaging Create/Update/Delete
Use existing:
- `/api/v1/mill-mitra/repackaging/*`

Behavior added:
- Source stock consumption and reversal are maintained through centralized source stock service.

## New Read APIs (Inventory View)
Added under existing stock-management controller:

1. `GET /api/v1/mill-mitra/stock-management/outsource-current-stock?outsourceMainProductId={id}`
2. `GET /api/v1/mill-mitra/stock-management/outsource-all-current-stocks`
3. `GET /api/v1/mill-mitra/stock-management/outsource-by-product?outsourceMainProductId={id}`

Response wrapper remains same:
- `GlobalResponse<T>`

## Stock Formula
Source stock (`RepackagingSourceStockStatement`) keeps:
- `opening`
- `production`  -> inward from outsource purchase delivery
- `repackagingIn`
- `dispatch`    -> source consumption (including repackaging usage)
- `adjustment`
- `closing = opening + production + repackagingIn - dispatch + adjustment`

For UI readability in repacking inventory view, response now also includes aliases:
- `openingQuantity` -> `opening`
- `repackedQuantity` -> `production`
- `usedQuantity` -> `dispatch`
- `inventoryAdjustmentQuantity` -> `adjustment`
- `closeQuantity` -> `closing`

## Backward Compatibility
- No old endpoint removed
- No response contract broken; only additive fields
- PO/challan/repackaging still work even when outsource field is absent
- Runtime activation controlled by feature property

## Notes for Frontend
- Frontend can continue existing payloads without change.
- To enable source-wise outsource stock, send `outsourceMainProductId` per product request line.
- Challan item response now includes `outsourceMainProductId` and `outsourceProductName` for linked lines.


