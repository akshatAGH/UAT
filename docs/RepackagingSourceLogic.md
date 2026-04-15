# Repackaging Source Logic Update

## Overview
Repackaging is no longer limited to outsource products only.

Now, a repackaging entry can consume source quantity from either:
- `outsourceMainProduct` (existing flow)
- `fromProductBagMapping` (new internal/branded flow)

Target stock is still recorded in `toProductBagMapping`.

## Why This Change
Business flow requires repacking from multiple source categories:
- Outsource products
- Internal products
- Branded products

So the source side is made flexible while keeping the same API surface.

## Layer-wise Changes

### 1) Entity change
File: `src/main/java/com/upheadmanagment/millmitra/entity/production/Repackaging.java`

`Repackaging` now stores:
- `outsourceMainProduct` (optional)
- `fromProductBagMapping` (optional)
- `toProductBagMapping` (required target)
- `quantity`

This allows one repackaging record to represent either source model.

### 2) DTO contract change
File: `src/main/java/com/upheadmanagment/millmitra/dto/request_response/production/RepackagingDTO.java`

`RepackagingDTO` includes both source references:
- `outsourceMainProduct`
- `fromProductBagMapping`

No separate endpoint and no separate major DTO were introduced.
Existing clients continue to work if they keep sending outsource source only.

### 3) Service logic change
File: `src/main/java/com/upheadmanagment/millmitra/service/production/RepackagingService.java`

Main updates:
- `resolveSourceReferences(...)`
  - Validates source IDs
  - Ensures request has at least one valid source
- `createRepackaging(...)`
  - Persists chosen source + target + quantity
  - Updates both target stock and source stock
- `updateRepackaging(...)`
  - Reverses old stock effect first
  - Applies new stock effect after update
- `deleteRepackaging(...)`
  - Soft deletes record
  - Reverses stock impact

## Stock Accounting Logic

### Target-side stock (finished/repacked output)
- Uses `StockStatement` (`repackagingIn` field)
- Update method: `stockUpdate(...)`
- Effect: increases/decreases target product stock based on create/update/delete delta

### Source-side stock (consumed input)
- Uses `RepackagingSourceStockStatement`
- File: `src/main/java/com/upheadmanagment/millmitra/entity/inventory/RepackagingSourceStockStatement.java`
- Repo: `src/main/java/com/upheadmanagment/millmitra/repository/inventory/RepackagingSourceStockStatementRepo.java`
- Update method: `sourceStockUpdate(...)`
- Effect: consumed quantity is tracked on source side (via `dispatch` impact in source ledger)

This keeps repackaging auditable as:
- input consumption from source
- output addition to target

## API Impact

### Endpoint remains same
- `POST /api/v1/mill-mitra/repackaging/create`
- `PUT /api/v1/mill-mitra/repackaging/update`
- `DELETE /api/v1/mill-mitra/repackaging/delete`

No new API is required for internal/branded source repacking.

## Request Examples

### A) Outsource source to internal/branded target
```json
{
  "outsourceMainProduct": { "id": 12 },
  "toProductBagMapping": { "id": 45 },
  "quantity": 120
}
```

### B) Internal/branded source to another target
```json
{
  "fromProductBagMapping": { "id": 33 },
  "toProductBagMapping": { "id": 45 },
  "quantity": 80
}
```

## Backward Compatibility
- Existing outsource-only payloads continue to work.
- Existing create/update/delete APIs remain unchanged.
- Soft delete behavior (`deleted` flag) is unchanged.

## Current Limitation / Follow-up
File: `src/main/java/com/upheadmanagment/millmitra/repository/production/RepackagingRepo.java`

`get-by-product` currently filters by `outsourceMainProduct.id`.
So internal-source specific filtering is not fully covered by that query yet.

If needed, add a combined filter API/query supporting:
- outsource source product ID
- internal/branded source productBagMapping ID

## Operational Guidance
For clean reporting and traceability, send only one source field in a request:
- either `outsourceMainProduct`
- or `fromProductBagMapping`

At least one source is mandatory.
