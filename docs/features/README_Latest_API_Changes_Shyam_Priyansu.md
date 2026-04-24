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

## 9) Production QC - Product-wise + Shift-wise Reports (Feature Based)

### Feature flag
- `feature.production_qc.shift_product_wise.enabled`

### Base URL for Production QC APIs
- `/api/v2/mill-mitra/ProductionQcService`

### Endpoints
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/get-form`
- `POST /api/v2/mill-mitra/ProductionQcService/Quality_Check/submit`
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/report?id={reportId}`
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/get-all-reports?fromDate={...}&toDate={...}&count={n}`
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/get-by-reference-id?referenceId={id}&shiftId={shiftId}&productBagMappingIds={id1,id2}`

### Shift/Product-wise behavior
- When feature is enabled, production QC is scoped by:
  - `referenceId`
  - `shiftId`
  - `productBagMappingId`
- Separate report is maintained for each finished goods product within a shift.
- `get-by-reference-id` supports filtering by both `shiftId` and one/many `productBagMappingIds`.

### Edit existing Production QC report
- Use same submit API (`POST .../Quality_Check/submit`).
- Submit existing report context (`qualityCheckReport.id` + same scope identifiers), backend updates existing scoped record.

### Sample submit request
```json
{
  "qualityCheckReport": {
    "id": 501,
    "referenceId": 8801,
    "elementId": 9,
    "processBy": 120,
    "productBagMappingId": 17,
    "shiftId": "6b65f2d1-2a7c-4f7d-9046-2d5b9a98f8f0",
    "shift": "DAY_SHIFT"
  },
  "userAnswers": [
    {
      "questionId": 101,
      "answer": "12.5",
      "accessKey": "moisture"
    },
    {
      "questionId": 102,
      "answer": "78.1",
      "accessKey": "hectorLiter"
    }
  ]
}
```

---

## 10) Quality Check Form Edit Feature (Purchase QC)

### Endpoints
- `GET /api/v1/mill-mitra/QcService/Quality_Check/get-form`
- `GET /api/v1/mill-mitra/QcService/Quality_Check/report?id={reportId}`
- `POST /api/v1/mill-mitra/QcService/Quality_Check/submit`

### Edit flow
1. Load existing report by ID.
2. Render form with old answers.
3. Submit corrected answers via same `submit` API.

### Lock condition
- If claim is finalized through:
  - `PUT /api/v1/mill-mitra/inbounding/update-claim-information?inboundId={id}&requestType=COMMIT`
- Then QC should be treated as non-editable in UI.

---

## 11) Repackaging Source Support (Outsource + Internal + Branded)

### Endpoints
- `POST /api/v1/mill-mitra/repackaging/create`
- `PUT /api/v1/mill-mitra/repackaging/update`
- `GET /api/v1/mill-mitra/repackaging/get-all`
- `GET /api/v1/mill-mitra/repackaging/get-by-id?requestId={id}`
- `GET /api/v1/mill-mitra/repackaging/get-by-date-range?startDate={...}&endDate={...}`

### Source options
- Outsource source: send `outsourceMainProduct.id`
- Internal/Branded source: send `fromProductBagMapping.id`

At least one source is required.

### Repackaging quantity fields
- `mainProductQuantity` (input source quantity used)
- `repackagedQuantity` (output quantity created)
- `inventoryAdjustment` (manual adjustment)
- `quantity` remains supported as backward-compatible fallback.

---

## 12) Production Consumption with Department-wise Categorization

### APIs
- Production Executive entry API:
  - `POST /api/v1/mill-mitra/consumption-report/create-inventory-usage`
- Existing inventory consumption API (same flow):
  - `PUT /api/v1/mill-mitra/inventory-actions/update-request`
- Department/user metadata API:
  - `GET /api/v1/mill-mitra/inventory-actions/get-user-information`

### Request body fields used
- `department` (Mechanical / Maintenance / Electrical / Housekeeping / Production / Others)
- `employeeName`
- `purpose`
- `inventoryRequestDTO[]`
  - `stockKeepingUnit`
  - `usedQuantity` (preferred explicit field)
  - `quantity` (fallback)
  - `millId` (optional per item)
  - `forWhom`

### Sample request
```json
{
  "purpose": "Shift usage",
  "employeeName": "Ravi Kumar",
  "department": "Mechanical",
  "inventoryRequestDTO": [
    {
      "stockKeepingUnit": "BAG-50KG-001",
      "usedQuantity": 12,
      "quantity": 12,
      "millId": 3,
      "forWhom": "Line-1"
    }
  ]
}
```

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
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/get-form`
- `POST /api/v2/mill-mitra/ProductionQcService/Quality_Check/submit`
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/report`
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/get-all-reports`
- `GET /api/v2/mill-mitra/ProductionQcService/Quality_Check/get-by-reference-id`
- `POST /api/v1/mill-mitra/repackaging/create`
- `PUT /api/v1/mill-mitra/repackaging/update`
- `GET /api/v1/mill-mitra/repackaging/get-all`
- `POST /api/v1/mill-mitra/consumption-report/create-inventory-usage`

---

## Postman Collection (Added)

Primary collection file (13 tickets):
- `collections/MillMitra_13_Tickets_APIs.postman_collection.json`

Additional focused collection:
- `api_collections/Production_QC_Repackaging_Consumption.postman_collection.json`

Included folders:
1. `Production QC Shift-Product Wise`
2. `Purchase QC Edit`
3. `Repackaging (Outsource/Internal/Branded)`
4. `Production Consumption Department-wise`

Configured variables:
- `token`
- `base_url_v1` = `http://localhost:8080/api/v1/mill-mitra`
- `base_url_v2` = `http://localhost:8080/api/v2/mill-mitra`
- `from_date`, `to_date`, `shift_id`, `reference_id`, `product_bag_mapping_id`
- `qc_report_id`, `source_product_bag_mapping_id`, `target_product_bag_mapping_id`
- `outsource_main_product_id`, `repackaging_id`, `mill_id`

### Import steps
1. Open Postman.
2. Click **Import**.
3. Select `collections/MillMitra_13_Tickets_APIs.postman_collection.json`.
4. Set `token` and update base URLs if environment differs.
5. Run requests folder-wise as per ticket flow.
