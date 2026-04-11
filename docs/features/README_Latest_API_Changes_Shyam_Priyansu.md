# Latest API and Request Body Changes (`shyam-agro/priyansu`)

This document captures the required API details for the latest ticket implementations in branch `shyam-agro/priyansu`.

Base URL: `/api/v1/mill-mitra`

> Note: For v1 APIs, keep sending `Process_language` header as per existing project convention.

---

## 1) Purchase Executive Pending Quantities in Transaction View

### Endpoint
- `GET /api/v1/mill-mitra/sauda/purchase-executive/pending-transactions-ui`

### Query Params
- `from-date` (optional): `yyyy-MM-dd'T'HH:mm:ss.SSS`
- `to-date` (optional): `yyyy-MM-dd'T'HH:mm:ss.SSS`

### Response additions (per transaction)
Each item now includes:
- `dealName`
- truck details:
  - `totalTruck`
  - `deliveredTruck`
  - `remainingTruckBalance`
- tonnage details:
  - `totalQuantityTonnage`
  - `deliveredQuantityTonnage`
  - `remainingQuantityTonnage`
- `transactionDetails` (full `SaudaBookDTO` for UI details)

### Sample response item
```json
{
  "saudaBookId": 1024,
  "dealName": "S-ABC-101",
  "saudaId": "S-ABC-101",
  "totalTruck": 10,
  "deliveredTruck": 7,
  "remainingTruckBalance": 3,
  "totalQuantityTonnage": 240.0,
  "deliveredQuantityTonnage": 168.5,
  "remainingQuantityTonnage": 71.5,
  "transactionDetails": {
    "id": 1024,
    "saudaId": "S-ABC-101"
  }
}
```

### Logic notes
- `remainingTruckBalance = max(totalTruck - deliveredTruck, 0)`
- `remainingQuantityTonnage = max(totalQuantityTonnage - deliveredQuantityTonnage, 0)`
- Delivered tonnage comes from inward delivered weight aggregation by `saudaBookId`.

---

## 2) Edit Deal from Purchase Transaction View and Deal View (Single API)

### Endpoint
- `PUT /api/v1/mill-mitra/sauda/deal/edit`

### Request body
Uses existing `SaudaBookDTO` (no separate API required).

Editable fields:
- **Deal Information**
  - `saudaBookId` (required)
  - `dealPrice`
  - `truckCount`
  - `quantity`
  - `expectedDeliveryDate`
- **Negotiation Details**
  - `negotiatedPrice`
  - `negotiatedTruckCount`
- **Deal Terms**
  - `saudaTerm` (linked terms payload)

### Sample request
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

### Business validations
- If sauda is `CLOSED`, update is blocked.
- Numeric fields must be `> 0` if provided.
- `truckCount` cannot be less than delivered trucks.
- `quantity` cannot be less than already delivered weight.

---

## 3) Shift-based Electric + Shooting Report

### Feature flag
Configure per profile in `feature*.properties`:
- `feature.shooting.shift_wise_report.enabled`

### Report endpoints
- API report:
  - `GET /api/v1/mill-mitra/shooting-report/get-shooting-report`
- CSV report:
  - `GET /api/v1/mill-mitra/csv-reports/shooting`

### Query params for shift filtering
- `shiftId` (optional)
- `shift` (optional: `DAY_SHIFT` / `NIGHT_SHIFT`)

### Data entry endpoint
- `POST /api/v1/mill-mitra/shooting-report/create`
- Request supports `shiftId` in `ShootingDTO`.

### Behavior
- When feature is **enabled**:
  - Report supports shift-wise data selection and filtering.
  - `get-shooting-report` response data is `List<ShootingDTO>`.
- When feature is **disabled**:
  - Existing non-shift behavior remains.
  - `get-shooting-report` returns single `ShootingDTO` (or `null`).

### Request example (report)
```http
GET /api/v1/mill-mitra/shooting-report/get-shooting-report?fromDate=2026-04-10T00:00:00&toDate=2026-04-10T23:59:59&shift=DAY_SHIFT
```

---

## 4) Gate Pass Time Fields + Dashboard Parked Vehicle Count

### A) Gate Pass response fields
Gate Pass DTO now carries:
- `inTime`
- `actualTime`
- `exitDateTime`

Relevant APIs:
- `GET /api/v1/mill-mitra/gate-pass/get/{id}`
- `GET /api/v1/mill-mitra/gate-pass/get`
- `GET /api/v1/mill-mitra/gate-pass/mill/get`
- and other gate-pass search APIs (same DTO response)

Behavior:
- `inTime` defaults to arrival time if missing.
- `actualTime` defaults to created/arrival timestamp if missing.
- `exitDateTime` is auto-resolved using latest weighbridge tare timestamp for the same truck (fallback to stored exit time).

### B) Purchase dashboard parked vehicles
Endpoint:
- `GET /api/v1/mill-mitra/dashboard/purchase/get-purchase-dashboard?millId={id}&requestDate={yyyy-MM-dd}&count={n}`

Response field added in `todayStockResponse`:
- `totalVehiclesParkedInsideFactory`

Behavior:
- Vehicle is counted parked if resolved gate-pass exit time is still `null`.

---

## 5) Production Consumption with Department Categorization

### Consumption update endpoint
- `PUT /api/v1/mill-mitra/inventory-actions/update-request`

### Request body change (`InventoryRequestBody`)
Supports:
- `department`
- `employeeName`
- `purpose`
- `inventoryRequestDTO` list

### Sample request
```json
{
  "inventoryRequestDTO": [
    {
      "stockKeepingUnit": "SKF-001",
      "quantity": 2,
      "forWhom": "Machine Team"
    }
  ],
  "purpose": "Line maintenance",
  "employeeName": "Ravi Kumar",
  "department": "Maintenance"
}
```

### Department/user support API
- `GET /api/v1/mill-mitra/inventory-actions/get-user-information`

Returns:
- users list
- departments list (currently configured in backend)

---

## 6) Weight Bridge Truck Visibility Fix in Purchase Inward

### Sync endpoint used by weighbridge
- `POST /api/v1/sync/weight`

### Request body (`WeightSyncRequest`)
```json
{
  "truckNumber": "UP34Y7651",
  "grossWeight": 1352321,
  "tareWeight": 21321,
  "timestamp": "2026-04-11T13:19:40"
}
```

`grossWeight` or `tareWeight` can come independently.

### Logic improvement
- Incoming tare pushes are merged into pending gross record for same truck in date window (same/previous day) instead of creating disconnected rows.
- Inward mapping now backfills gross/tare/net from synced weight data when inward weight fields are missing.

### Impact
- Reduces cases where some trucks had hidden/incomplete weight bridge info in Purchase Inward view.

---

## 7) Sales Manager Order History Scope (Only Created or Associated Orders)

### Endpoint
- `GET /api/v2/mill-mitra/features/order/get-all`

### Query Params
- `userId` (optional)
- `distributorId` (optional)
- `retailerId` (optional)
- `visitId` (optional)

### Behavior for `SALE_MANAGER`
When logged-in user active role is `SALE_MANAGER`, API scope is automatically restricted to:
- orders created by the sales manager (`createdBy = loggedInSalesManagerId`)
- or orders associated via mapped customers:
  - distributor in assigned distributor list
  - retailer in assigned retailer list (derived from assigned distributors)

Additional notes:
- `userId` filter is ignored for `SALE_MANAGER` (backend enforces logged-in scope).
- If no distributor/retailer assignment exists, sales manager still sees own created orders.
- Existing optional filters (`distributorId`, `retailerId`, `visitId`) still apply within this scope.

### Ticket impact
- Sales Manager order history no longer shows all users' orders.
- It now shows only created or associated orders.

---

## 8) QC Edit by Admin + Non-editable After Claim Amount Entry

### A) Fetch QC data before edit
- `GET /api/v1/mill-mitra/QcService/Quality_Check/report?id={qualityCheckReportId}`

Use this to load the existing QC answers and show editable fields for Admin correction.

### B) Submit QC correction
- `POST /api/v1/mill-mitra/QcService/Quality_Check/submit`

Request body: `QCFieldValuesDTO`
- `qualityCheckReport` (include report identifiers and context)
- `userAnswers` (updated QC field answers)

### C) Claim amount APIs (lock trigger flow)
- `GET /api/v1/mill-mitra/inbounding/get-claim-information?inboundId={inboundId}`
- `PUT /api/v1/mill-mitra/inbounding/update-claim-information?inboundId={inboundId}&requestType=COMMIT`

Request body for claim update: `ClaimInformation`

Operational guidance:
- Once claim amount is entered/finalized from claim flow (`requestType=COMMIT`), UI should mark QC as non-editable.
- Admin QC correction should be allowed only before claim finalization.

### Ticket impact
- Admin can correct Lab In-charge QC entry mistakes.
- After claim amount finalization, QC becomes locked for editing.

---

## Quick Reference (All APIs in this release)
- `GET /api/v1/mill-mitra/sauda/purchase-executive/pending-transactions-ui`
- `PUT /api/v1/mill-mitra/sauda/deal/edit`
- `GET /api/v1/mill-mitra/shooting-report/get-shooting-report`
- `POST /api/v1/mill-mitra/shooting-report/create`
- `GET /api/v1/mill-mitra/csv-reports/shooting`
- `GET /api/v1/mill-mitra/gate-pass/get/{id}`
- `GET /api/v1/mill-mitra/gate-pass/get`
- `GET /api/v1/mill-mitra/gate-pass/mill/get`
- `GET /api/v1/mill-mitra/dashboard/purchase/get-purchase-dashboard`
- `PUT /api/v1/mill-mitra/inventory-actions/update-request`
- `GET /api/v1/mill-mitra/inventory-actions/get-user-information`
- `POST /api/v1/sync/weight`
- `GET /api/v2/mill-mitra/features/order/get-all`
- `GET /api/v1/mill-mitra/QcService/Quality_Check/report`
- `POST /api/v1/mill-mitra/QcService/Quality_Check/submit`
- `GET /api/v1/mill-mitra/inbounding/get-claim-information`
- `PUT /api/v1/mill-mitra/inbounding/update-claim-information`
