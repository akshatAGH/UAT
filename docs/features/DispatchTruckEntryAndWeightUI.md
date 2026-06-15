# Dispatch Truck Entry & Dispatch Weight — UI Implementation Guide

This document describes how the frontend should integrate **Dispatch Truck Entry** (outbound gate record, similar to inward Gate Pass) and **Dispatch Weight** (weighbridge weights linked to a dispatch delivery).

---

## 1) Overview

| Feature | Purpose | Primary users |
|---|---|---|
| **Dispatch Truck Entry** | Record truck arrival/exit at the mill gate for outbound dispatch | `SECURITY_GUARD`, `DISPATCH_SUPERVISOR` |
| **Dispatch Weight** | Store gross/tare/net weights for a dispatch delivery | `DISPATCH_SUPERVISOR`, weighbridge operator |

### How they relate

```mermaid
flowchart LR
    A[Security creates Dispatch Truck Entry] --> B[Truck at loading bay]
    B --> C[Dispatch Delivery created / linked]
    C --> D[Empty DispatchWeight auto-created]
    D --> E[Weighbridge sync OR manual weight update]
    E --> F[Exit time resolved on truck entry]
```

- **Dispatch Truck Entry** is a standalone gate record (like Gate Pass for inward).
- **Dispatch Weight** is always tied to one `dispatchDeliveryId` (1 record per dispatch).
- When a dispatch delivery is created, backend auto-creates an empty `DispatchWeight` row.
- Weighbridge data (`POST /api/v1/sync/weight`) can populate weights via `WeightSync`.
- If `exitDateTime` is not set on truck entry, backend resolves it from the latest tare weighbridge reading for the same truck number.

---

## 2) Common API Conventions

### Base URL

```
/api/v1/mill-mitra
```

### Required headers

| Header | Value | Notes |
|---|---|---|
| `Authorization` | `Bearer <jwt>` | Required on all endpoints |
| `Process_language` | `en` or `hi` | Required on all `/api/v1/mill-mitra/` routes except auth/callbacks |

### Response wrapper

All endpoints return:

```json
{
  "status": 200,
  "message": "Success",
  "data": { }
}
```

### Date/time format

All timestamps use:

```
yyyy-MM-dd'T'HH:mm:ss.SSS
```

Timezone: `Asia/Kolkata`

### Pagination shape

When paginated list APIs return `ContainWithPageInformation`:

```json
{
  "Content": [ /* array of records */ ],
  "pagination": {
    "currentPage": 0,
    "totalItems": 25,
    "totalPages": 3
  }
}
```

> Note: pagination field names use `Content` (capital C) and `currentPage` / `totalItems` / `totalPages`.

---

## 3) Dispatch Truck Entry

Outbound gate pass equivalent. Use the **mill-scoped** endpoints (`/mill/...`) for normal app users. Admin/global endpoints (`/get`, `/search/...` without `/mill`) are for admin views.

### 3.1 Recommended screens

| Screen | Description | Primary API |
|---|---|---|
| **Today's truck list** | List trucks entered today for user's mills | `GET /dispatch-truck-entry/mill/get` |
| **Create entry** | Security guard records truck at gate | `POST /dispatch-truck-entry/create` |
| **Entry detail** | View single record + exit status | `GET /dispatch-truck-entry/get/{id}` |
| **Edit entry** | Update driver, challan, parking, exit time | `PUT /dispatch-truck-entry/update/{id}` |
| **Search** | By truck / challan / customer / date / bay | `/mill/search/...` variants |

### 3.2 Field reference (`DispatchTruckEntryDTO`)

| Field | Type | Create | Update | UI notes |
|---|---|---|---|---|
| `id` | Long | — | — | Read-only; from response |
| `entryNumber` | String | Optional | Optional | Auto-generated as `DT-YYYYMMDD-XXXX` if omitted |
| `truckNumber` | String | **Required** | Optional | Primary search key |
| `truckImage` | String | Optional | Optional | Defaults to `{baseUrl}/media/truck.png` |
| `entryDate` | DateTime | Optional | Optional | Defaults to now |
| `inTime` | DateTime | Optional | Optional | Defaults to `entryDate` |
| `actualTime` | DateTime | Optional | Optional | Defaults to now on create |
| `exitDateTime` | DateTime | Optional | Optional | Accept alias `exitTime` in request. Auto-resolved from weighbridge if null |
| `driverName` | String | Optional | Optional | |
| `driverImage` | String | Optional | Optional | Image upload URL |
| `challanNumber` | String | Optional | Optional | Searchable |
| `challanId` | Long | Optional | Optional | Link to delivery challan |
| `dispatchId` | Long | Optional | Optional | Link to dispatch delivery |
| `invoiceNumber` | String | Optional | Optional | |
| `invoiceDate` | DateTime | Optional | Optional | |
| `invoiceImage` | String | Optional | Optional | |
| `customer` | String | Optional | Optional | Party name; auto-resolves `customerId` |
| `customerId` | Long | Optional | — | Set by backend from party lookup |
| `customerEntity` | Object | — | — | Read-only `PartyDto` in response |
| `weight` | Decimal | Optional | Optional | Declared/load weight |
| `weightUnit` | String | Optional | Optional | e.g. `MT`, `KG` |
| `bags` | Integer | Optional | Optional | |
| `freightAmount` | Decimal | Optional | Optional | |
| `destination` | String | Optional | Optional | Delivery destination |
| `parkingStation` | String | Optional | Optional | Loading bay / parking slot |
| `assignedToDispatch` | Boolean | Optional | Optional | Default `false` |
| `createdAt` | DateTime | — | — | From `BaseDTO` |
| `updatedAt` | DateTime | — | — | From `BaseDTO` |
| `associatedMillIds` | Long[] | — | — | Auto-set from logged-in user's mills |

### 3.3 Gate Pass parity (for UI reuse)

| Gate Pass (inward) | Dispatch Truck Entry (outbound) |
|---|---|
| `gatePassNumber` | `entryNumber` |
| `supplier` | `customer` |
| `arrivalFrom` | `destination` |
| `assignedToSauda` | `assignedToDispatch` |
| `arrivalDate` | `entryDate` |
| Search by invoice | Search by challan + customer |

You can largely reuse the Gate Pass form layout and swap labels/fields above.

### 3.4 API endpoints

#### Create

```
POST /api/v1/mill-mitra/dispatch-truck-entry/create
```

**Minimal request**

```json
{
  "truckNumber": "HR26AB1234",
  "driverName": "Ramesh Kumar",
  "customer": "ABC Traders",
  "challanNumber": "CH-2026-001",
  "destination": "Delhi",
  "parkingStation": "Bay-2"
}
```

**Sample response (`201 Created`)**

```json
{
  "status": 201,
  "message": "Success",
  "data": {
    "id": 15,
    "entryNumber": "DT-20260615-0001",
    "truckNumber": "HR26AB1234",
    "truckImage": "https://api.example.com/media/truck.png",
    "entryDate": "2026-06-15T10:30:00.000",
    "inTime": "2026-06-15T10:30:00.000",
    "actualTime": "2026-06-15T10:30:05.000",
    "exitDateTime": null,
    "driverName": "Ramesh Kumar",
    "challanNumber": "CH-2026-001",
    "customer": "ABC Traders",
    "customerId": 42,
    "destination": "Delhi",
    "parkingStation": "Bay-2",
    "assignedToDispatch": false,
    "associatedMillIds": [1]
  }
}
```

#### Update

```
PUT /api/v1/mill-mitra/dispatch-truck-entry/update/{id}
```

Send only fields to change (partial update supported).

```json
{
  "exitDateTime": "2026-06-15T14:45:00.000",
  "parkingStation": "Exit Gate"
}
```

#### Get by ID

```
GET /api/v1/mill-mitra/dispatch-truck-entry/get/{id}
```

#### List (mill-scoped — use for app)

```
GET /api/v1/mill-mitra/dispatch-truck-entry/mill/get
GET /api/v1/mill-mitra/dispatch-truck-entry/mill/get?page=0&size=20
```

#### List (admin / date filter)

```
GET /api/v1/mill-mitra/dispatch-truck-entry/get
GET /api/v1/mill-mitra/dispatch-truck-entry/get?request-date=2026-06-15
GET /api/v1/mill-mitra/dispatch-truck-entry/get?request-date=2026-06-15&page=0&size=20
```

`request-date` accepts:
- `yyyy-MM-dd`
- `yyyy-MM-dd'T'HH:mm:ss.SSS`
- ISO offset/zoned datetime (date portion is used)

#### Search (mill-scoped)

| Endpoint | Query param |
|---|---|
| `GET .../mill/search/truck-number` | `truckNumber` |
| `GET .../mill/search/challan-number` | `challanNumber` |
| `GET .../mill/search/customer` | `customer` |
| `GET .../mill/search/parking-station` | `parkingStation` |
| `GET .../mill/search/date-range` | `startDate`, `endDate`, optional `page`, `size` |

Date range example:

```
GET /api/v1/mill-mitra/dispatch-truck-entry/mill/search/date-range
  ?startDate=2026-06-01T00:00:00.000
  &endDate=2026-06-15T23:59:59.000
  &page=0
  &size=20
```

#### Delete (soft)

```
DELETE /api/v1/mill-mitra/dispatch-truck-entry/delete/{id}
```

Response `data`: `true`

### 3.5 UI list columns (suggested)

| Column | Field | Badge / logic |
|---|---|---|
| Entry No. | `entryNumber` | |
| Truck | `truckNumber` | Show `truckImage` thumbnail |
| Customer | `customer` or `customerEntity.name` | |
| Challan | `challanNumber` | |
| In Time | `inTime` | |
| Exit Time | `exitDateTime` | Show **Parked** badge if `null` |
| Bay | `parkingStation` | |
| Destination | `destination` | |

### 3.6 Parked truck indicator

A truck is considered **still inside the factory** when `exitDateTime` is `null` after the API response is resolved.

UI should show:
- Green / "Inside" when `exitDateTime == null`
- Grey / "Exited" when `exitDateTime != null`

This mirrors Gate Pass parked-vehicle logic on the purchase dashboard.

### 3.7 Error messages

| Key | English message | HTTP |
|---|---|---|
| `DispatchTruckEntryService.create.AppException.message` | An error occurred while creating the dispatch truck entry. | 500 |
| `DispatchTruckEntryService.update.AppException.message` | An error occurred while updating the dispatch truck entry. | 500 |
| `DispatchTruckEntryService.entry.EntityNotFoundException.message` | Dispatch truck entry isn't found for the provided ID. | 404 |

---

## 4) Dispatch Weight

Weight record for a dispatch delivery. Usually edited from the **Dispatch Detail** screen, not as a standalone list (though a list API exists).

### 4.1 Lifecycle

1. User creates a dispatch delivery → backend calls `createEmptyDispatchWeight(dispatchDeliveryId)`.
2. UI loads dispatch detail → `dispatchWeight` is embedded in `DispatchDeliveryDTO`.
3. Weighbridge posts to `/api/v1/sync/weight` → weights may appear without manual entry.
4. User can manually create/update weights via `/dispatch-weights` APIs.

### 4.2 Where to read weight in UI

Prefer loading from dispatch detail:

```
GET /api/v1/mill-mitra/dispatchDeliveryService/get/{id}
```

Response includes:

```json
{
  "id": 101,
  "challanId": 55,
  "dispatchStatus": "PENDING",
  "dispatchWeight": {
    "id": 12,
    "dispatchDeliveryId": 101,
    "weightTime": null,
    "grossWeight": null,
    "tareWeight": null,
    "extraWeight": null,
    "netWeight": null
  },
  "deliveryLog": [
    {
      "truckName": "HR26AB1234",
      "transporterName": "XYZ Transport",
      "inTime": "10:30",
      "outTime": null
    }
  ]
}
```

**Weight enrichment rule:** If `grossWeight` and `netWeight` are both null on the stored record, backend fills them from linked `WeightSync` data when returning dispatch detail.

### 4.3 Field reference (`DispatchWeightDTO`)

| Field | Type | Create | Update | UI notes |
|---|---|---|---|---|
| `id` | Long | — | **Required** | Required for update/delete |
| `dispatchDeliveryId` | Long | **Required** | Optional | One active weight per dispatch delivery |
| `weightTime` | DateTime | Optional | Optional | When weighing happened |
| `grossWeight` | Decimal | Optional | Optional | Loaded truck weight |
| `tareWeight` | Decimal | Optional | Optional | Empty truck weight |
| `extraWeight` | Decimal | Optional | Optional | Additional adjustment |
| `netWeight` | Decimal | Optional | Optional | Usually `gross - tare`; can be sent explicitly |
| `createdAt` | DateTime | — | — | From `BaseDTO` |
| `associatedMillIds` | Long[] | — | — | Auto-set |

### 4.4 Recommended UI section (inside Dispatch Detail)

```
┌─────────────────────────────────────────┐
│ Dispatch #101          Status: LOADING    │
├─────────────────────────────────────────┤
│ Truck: HR26AB1234   Transporter: XYZ    │
├─────────────────────────────────────────┤
│ WEIGHT DETAILS                          │
│  Gross Weight:  [________] MT           │
│  Tare Weight:   [________] MT           │
│  Extra Weight:  [________] MT           │
│  Net Weight:    24.50 MT (auto-calc)    │
│  Weight Time:   [datetime picker]       │
│                        [Save Weights]   │
└─────────────────────────────────────────┘
```

**Client-side net weight suggestion:**

```
netWeight = grossWeight - tareWeight + (extraWeight ?? 0)
```

Send calculated `netWeight` on save if the field is editable; backend accepts explicit value.

### 4.5 API endpoints

#### Create

```
POST /api/v1/mill-mitra/dispatch-weights/create
```

> Only needed if empty auto-created record was deleted or missing. Normally use **update** on the auto-created row.

```json
{
  "dispatchDeliveryId": 101,
  "weightTime": "2026-06-15T11:00:00.000",
  "grossWeight": 30.5,
  "tareWeight": 6.0,
  "extraWeight": 0,
  "netWeight": 24.5
}
```

**Validation:** Returns `400` if a weight record already exists for the same `dispatchDeliveryId`.

#### Update

```
PUT /api/v1/mill-mitra/dispatch-weights/update
```

Partial update — send `id` plus fields to change:

```json
{
  "id": 12,
  "grossWeight": 30.5,
  "tareWeight": 6.0,
  "netWeight": 24.5,
  "weightTime": "2026-06-15T11:00:00.000"
}
```

#### Get all (admin / debug)

```
GET /api/v1/mill-mitra/dispatch-weights/getAll
```

Returns all non-deleted weight records. Prefer dispatch detail API for normal UI.

#### Delete (soft)

```
DELETE /api/v1/mill-mitra/dispatch-weights/delete?id={id}
```

### 4.6 Error messages

| Key | English message | HTTP |
|---|---|---|
| `DispatchService.badRequest.message` | Your request is not valid. Please check and try again. | 400 |
| `DispatchWeightService.createDispatchWeight.InvalidArgumentException.message` | A dispatch weight record for dispatch delivery ID {0} already exists. | 400 |
| `DispatchWeightService.createDispatchWeight.AppException.message` | An error occurred while creating the dispatch weight. | 500 |
| `DispatchWeightService.global.dispatchWeight.EntityNotFoundException.message` | Dispatch weight isn't found for the given ID. | 404 |

---

## 5) End-to-end UI flow

### Flow A — Security guard (truck entry only)

```
1. Open "Dispatch Truck Entry" screen
2. GET /dispatch-truck-entry/mill/get?page=0&size=20
3. Tap "New Entry"
4. Fill truckNumber, driverName, customer, challanNumber, parkingStation
5. POST /dispatch-truck-entry/create
6. Show entryNumber + inTime on success
7. On truck exit:
   - PUT /dispatch-truck-entry/update/{id} with exitDateTime
   - OR leave exitDateTime null and let weighbridge tare auto-resolve it
```

### Flow B — Dispatch supervisor (dispatch + weight)

```
1. Create / open dispatch delivery
   GET /dispatchDeliveryService/get/{id}
2. Show embedded dispatchWeight (may be empty initially)
3. After loading completes, capture weights:
   PUT /dispatch-weights/update { id, grossWeight, tareWeight, netWeight, weightTime }
4. Optionally link challan on truck entry:
   PUT /dispatch-truck-entry/update/{entryId} { challanId, dispatchId, assignedToDispatch: true }
```

### Flow C — Weighbridge integration (no direct UI call)

Weighbridge system posts to:

```
POST /api/v1/sync/weight
```

Backend links reading to `dispatchWeightId` when truck/dispatch is matched. UI should **refresh dispatch detail** after a short delay or on pull-to-refresh to show synced weights.

---

## 6) Related APIs (cross-feature)

| API | Use in UI |
|---|---|
| `GET /dispatchDeliveryService/get/{id}` | Load dispatch + weight + delivery log |
| `PUT /dispatchDeliveryService/information-update` | Update truck/transporter in delivery log |
| `PUT /dispatchDeliveryService/link-challan` | Link challan to dispatch |
| `POST /sync/weight` | Weighbridge (external); UI only refreshes |
| `GET /gate-pass/mill/get` | Reference for inward gate UI pattern |

---

## 7) TypeScript interfaces (suggested)

```typescript
interface GlobalResponse<T> {
  status: number;
  message: string;
  data: T;
}

interface DispatchTruckEntry {
  id?: number;
  entryNumber?: string;
  truckNumber: string;
  truckImage?: string;
  entryDate?: string;
  inTime?: string;
  actualTime?: string;
  exitDateTime?: string;
  driverName?: string;
  driverImage?: string;
  challanNumber?: string;
  challanId?: number;
  dispatchId?: number;
  invoiceNumber?: string;
  invoiceDate?: string;
  invoiceImage?: string;
  customer?: string;
  customerId?: number;
  customerEntity?: PartyDto;
  weight?: number;
  weightUnit?: string;
  bags?: number;
  freightAmount?: number;
  destination?: string;
  parkingStation?: string;
  assignedToDispatch?: boolean;
  createdAt?: string;
  updatedAt?: string;
  associatedMillIds?: number[];
}

interface DispatchWeight {
  id?: number;
  dispatchDeliveryId: number;
  weightTime?: string;
  grossWeight?: number | null;
  tareWeight?: number | null;
  extraWeight?: number | null;
  netWeight?: number | null;
  createdAt?: string;
  associatedMillIds?: number[];
}

interface PaginatedResponse<T> {
  Content: T[];
  pagination: {
    currentPage: number;
    totalItems: number;
    totalPages: number;
  };
}
```

---

## 8) QA checklist

### Dispatch Truck Entry
- [ ] Create with only `truckNumber` — entry number and times auto-filled
- [ ] `customer` text resolves `customerEntity` in response
- [ ] Mill user only sees records for their mills (`/mill/get`)
- [ ] `exitTime` alias works same as `exitDateTime`
- [ ] Parked badge shows when `exitDateTime` is null
- [ ] Search by truck/challan/customer returns filtered list
- [ ] Pagination returns `Content` + `pagination` object
- [ ] 404 on wrong id or other mill's record

### Dispatch Weight
- [ ] New dispatch delivery returns empty `dispatchWeight` object
- [ ] Update with only `id` + changed fields works
- [ ] Duplicate create for same `dispatchDeliveryId` returns 400
- [ ] Weighbridge sync populates weights on dispatch detail refresh
- [ ] `netWeight` displays correctly when only gross/tare synced

---

## 9) Telemetry features (analytics)

| Feature ID | Trigger |
|---|---|
| `DISPATCH_TRUCK_ENTRY_GENERATE` | `POST /dispatch-truck-entry/create` |
| `UPDATE_DISPATCH_WEIGHT` | `PUT /dispatch-weights/update` |

---

## 10) Quick API summary

### Dispatch Truck Entry

| Method | Path |
|---|---|
| POST | `/dispatch-truck-entry/create` |
| PUT | `/dispatch-truck-entry/update/{id}` |
| GET | `/dispatch-truck-entry/get/{id}` |
| GET | `/dispatch-truck-entry/get` |
| GET | `/dispatch-truck-entry/mill/get` |
| DELETE | `/dispatch-truck-entry/delete/{id}` |
| GET | `/dispatch-truck-entry/mill/search/truck-number` |
| GET | `/dispatch-truck-entry/mill/search/challan-number` |
| GET | `/dispatch-truck-entry/mill/search/customer` |
| GET | `/dispatch-truck-entry/mill/search/date-range` |
| GET | `/dispatch-truck-entry/mill/search/parking-station` |

### Dispatch Weight

| Method | Path |
|---|---|
| POST | `/dispatch-weights/create` |
| PUT | `/dispatch-weights/update` |
| GET | `/dispatch-weights/getAll` |
| DELETE | `/dispatch-weights/delete?id={id}` |
