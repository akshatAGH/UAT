# Visit Plan (Market Plan) & Market Expense — Admin & APK Implementation Guide

This document covers UI/API integration for:

| Business name | Backend module | Base path |
|---|---|---|
| **Visit Plan** | `MarketPlan` | `/api/v2/mill-mitra/features/market-plan` |
| **Market Expense** | `Expense` + `MarketVisitExpense` report | `/api/v2/mill-mitra/features/expense` |
| **Expense rates (DA / per KM)** | `ExpenseConfiguration` | `/api/v2/mill-mitra/features/expense-config` |

Related features used by market expense calculation: **Attendance**, **Visit**, **Routes**.

---

## 1) Common conventions

### Headers (all endpoints)

| Header | Value |
|---|---|
| `Authorization` | `Bearer <jwt>` |
| `Process_language` | `en` or `hi` |

### Response wrapper

```json
{
  "status": 200,
  "message": "Success",
  "data": { }
}
```

### Date formats

| Context | Format | Example |
|---|---|---|
| Plan date | `yyyy-MM-dd` | `2026-06-15` |
| Expense date | `yyyy-MM-dd` | `2026-06-15` |
| Timestamps (BaseDTO) | `yyyy-MM-dd'T'HH:mm:ss.SSS` | `2026-06-15T10:30:00.000` |
| Attendance / summary times | `HH:mm:ss` | `09:15:00` |

### Roles

| Role | Visit Plan | Market Expense |
|---|---|---|
| Sales person (APK) | Create/view own plans | Submit & view own expenses |
| `SALE_HEAD` | View team plans, approve expenses | Approve/reject expenses |
| `ADMIN` | All plans, all users | All expenses, expense config |

---

## 2) Feature relationship

```mermaid
flowchart TB
    subgraph Admin
        A1[Set expense config per salesperson]
        A2[View all visit plans]
        A3[Approve / reject expenses]
        A4[Market visit expense report]
    end

    subgraph APK
        B1[Create visit plan for a date]
        B2[Mark attendance check-in/out]
        B3[Record retailer visits]
        B4[Submit travel expense with kms]
        B5[View expense summary]
    end

    A1 --> B4
    B1 --> B3
    B2 --> A4
    B3 --> A4
    B4 --> A3
    B4 --> A4
```

**Market visit expense report** is computed server-side from:
- Attendance (check-in / check-out)
- Visits (visit hours, market hours)
- `TRAVEL_CONVEYANCE` expense (kms, mode of travel, route)
- All expense amounts for the day (summed into `total`)
- Expense configuration (`dailyAllowance` only; `ratePerKm` is derived as `total ÷ kms`)

A day appears in the report only when attendance has check-in or check-out for that date.

---

## 3) Visit Plan (Market Plan)

Planned market visit for a sales executive: route, distributor, planned date, expected retailer count.

### 3.1 Data model

#### Request — `MarketPlanRequest`

| Field | Type | Required | Notes |
|---|---|---|---|
| `id` | Long | Update only | Plan ID |
| `userId` | Long | Recommended | Sales person ID |
| `routeId` | Long | Yes | From Routes API |
| `plannedDate` | LocalDate | Yes | `yyyy-MM-dd` |
| `associatedTrader` | Long | Optional | Distributor / trader (`Customer` ID) |
| `retailerCount` | Integer | Optional | Planned retailer visits |

#### Response — `MarketPlanResponse`

| Field | Type | Notes |
|---|---|---|
| `id` | Long | Plan ID |
| `plannedDate` | LocalDate | |
| `user` | `UserDTO` | Sales person details |
| `route` | `RoutesResponse` | Route name, area, geofence |
| `distributor` | `CustomerDto` | Trader/distributor |
| `retailerCount` | Integer | |
| `createdAt` / `updatedAt` | DateTime | From `BaseDTO` |

### 3.2 API endpoints

| Method | Path | Platform |
|---|---|---|
| POST | `/market-plan/create` | Admin, APK |
| PUT | `/market-plan/update` | Admin, APK |
| DELETE | `/market-plan/{planId}` | Admin, APK |
| GET | `/market-plan/{planId}` | Admin, APK |
| GET | `/market-plan/user/current` | **APK** |
| GET | `/market-plan/user/{userId}` | **Admin** |
| GET | `/market-plan/all` | **Admin** |
| GET | `/market-plan/route/{routeId}` | Admin, APK |
| GET | `/market-plan/trader/{traderId}` | Admin, APK |
| GET | `/market-plan/date-range?startDate=&endDate=` | **APK** (current user) |

---

## 4) Market Expense

Individual expense claims submitted by sales persons. Travel/conveyance expenses feed the market visit expense report.

### 4.1 Enums

**ExpenseType**

| Value | UI label (suggested) |
|---|---|
| `TRAVEL_CONVEYANCE` | Travel / Conveyance |
| `MEALS_ENTERTAINMENT` | Meals & Entertainment |
| `MATERIALS_SUPPLIES` | Materials & Supplies |
| `LABOUR_CHARGES` | Labour Charges |
| `EQUIPMENT_RENTAL` | Equipment Rental |
| `OTHER_EXPENSES` | Other (default if omitted) |

**ExpenseStatus**

| Value | UI badge |
|---|---|
| `PENDING` | Yellow — awaiting approval |
| `APPROVED` | Green — reimbursed |
| `REJECTED` | Red |

**ModeOfTravel** (for travel expenses)

| Value | UI label |
|---|---|
| `TWO_WHEELER` | Two Wheeler |
| `FOUR_WHEELER` | Four Wheeler |
| `PUBLIC_TRANSPORT` | Public Transport |

### 4.2 Request — `ExpenseRequest`

| Field | Type | Create | Update | Notes |
|---|---|---|---|---|
| `id` | Long | — | **Required** | |
| `expenseDate` | LocalDate | Yes | Optional | |
| `expenseType` | ExpenseType | Optional | Optional | Defaults to `OTHER_EXPENSES` |
| `amount` | Decimal | Yes | Optional | Claim amount |
| `remarks` | String | Optional | Optional | |
| `imageUrl` | String | Optional | Optional | Bill/receipt image URL |
| `modeOfTravel` | ModeOfTravel | Travel only | Optional | |
| `kms` | Integer | Travel only | Optional | Distance travelled |
| `routeId` | Long | Optional | — | Auto-resolved if omitted |
| `visitId` | Long | Optional | — | Used only for route auto-resolution; **not stored** |

**Route auto-resolution (create only):**
1. If `visitId` provided → match visit GPS to nearest route geofence
2. Else → use last visit of the expense date for logged-in user
3. Else → `routeId` remains null

### 4.3 Response — `ExpenseResponse`

| Field | Type | Notes |
|---|---|---|
| `id` | Long | |
| `userId` | Long | Owner |
| `user` | `UserDTO` | Read-only |
| `expenseDate` | LocalDate | |
| `expenseType` | ExpenseType | |
| `expenseStatus` | ExpenseStatus | `PENDING` on create |
| `amount` | Decimal | |
| `remarks` | String | |
| `imageUrl` | String | |
| `modeOfTravel` | ModeOfTravel | |
| `kms` | Integer | |
| `route` | `RoutesResponse` | Resolved route |

### 4.4 Expense API endpoints

| Method | Path | Platform | Notes |
|---|---|---|---|
| POST | `/expense/create` | **APK** | Status set to `PENDING` |
| PUT | `/expense/update` | **APK** | Only while `PENDING` (business rule on UI) |
| PUT | `/expense/approve-or-reject?expenseId=&status=` | **Admin** | `ADMIN` or `SALE_HEAD` only |
| GET | `/expense/get-all?expenseStatus=&userId=` | Both | Admin: all users; APK: own only |
| GET | `/expense/get-summary` | **APK** | Dashboard totals |
| GET | `/expense/market-visit-expense-summary?salesPersonId=&from=&to=` | **Admin** | Daily reimbursement report |

### 4.5 Expense configuration (Admin setup)

Required before market visit expense report works for a salesperson.

**Base:** `/api/v2/mill-mitra/features/expense-config`

| Method | Path | Description |
|---|---|---|
| POST | `/` | Create config for a user |
| PUT | `/` | Update `ratePerKm` / `dailyAllowance` |
| GET | `/user/{userId}` | Get config for salesperson |
| GET | `/{id}` | Get by config ID |
| GET | `/` | List all configs |
| DELETE | `/{id}` | Soft delete |

**Request — `ExpenseConfigurationRequest`**

```json
{
  "userId": 25,
  "ratePerKm": 8.50,
  "dailyAllowance": 500.00
}
```

**Response — `ExpenseConfigurationResponse`**

```json
{
  "id": 3,
  "userId": 25,
  "userName": "Ravi Kumar",
  "ratePerKm": 8.50,
  "dailyAllowance": 500.00
}
```

One active config per user. Duplicate create returns `400`.

### 4.6 Market visit expense summary

**Endpoint**

```
GET /api/v2/mill-mitra/features/expense/market-visit-expense-summary
  ?salesPersonId={userId}
  &from={yyyy-MM-dd}
  &to={yyyy-MM-dd}
```

**Response:** `List<MarketVisitExpenseDTO>`

| Field | Type | Description |
|---|---|---|
| `date` | LocalDate | Report date |
| `checkInTime` | LocalTime | From attendance |
| `checkOutTime` | LocalTime | From attendance |
| `marketHours` | String | e.g. `"8.30 HRS"` (check-in → last visit end) |
| `visitHours` | String | e.g. `"05:45"` (sum of all visits) |
| `route` | `RoutesResponse` | From travel expense route |
| `modeOfTravel` | String | Enum name e.g. `TWO_WHEELER` |
| `kms` | Integer | Sum of `kms` from all `TRAVEL_CONVEYANCE` expenses for that date |
| `ratePerKm` | Decimal | `total ÷ kms` (derived from actual expense claims) |
| `total` | Decimal | Sum of all expense amounts for that date |
| `dailyAllowance` | Decimal | From expense config |
| `grandTotal` | Decimal | `total + dailyAllowance` |

**Sample row**

```json
{
  "date": "2026-06-15",
  "checkInTime": "09:00:00",
  "checkOutTime": "18:30:00",
  "marketHours": "8.30 HRS",
  "visitHours": "05:45",
  "route": {
    "id": 12,
    "routeName": "JHUNSI/HANUMANGANJ",
    "areaCovered": "Allahabad East"
  },
  "modeOfTravel": "TWO_WHEELER",
  "kms": 45,
  "ratePerKm": 8.50,
  "total": 382.50,
  "dailyAllowance": 500.00,
  "grandTotal": 882.50
}
```

**Prerequisites for a row to appear:**
- Salesperson has expense configuration
- Attendance exists for that date with check-in or check-out
- (Recommended) `TRAVEL_CONVEYANCE` expense with `kms` for accurate travel total

---

## 5) Admin web implementation

### 5.1 Navigation (suggested)

```
Sales / Broker App
├── Visit Plans
│   ├── All Plans (calendar + table)
│   └── Plan by Salesperson
├── Expenses
│   ├── Pending Approvals
│   ├── All Expenses (filter by user / status)
│   └── Market Visit Expense Report
└── Settings
    └── Expense Configuration (rate/KM, DA per user)
```

### 5.2 Visit Plan — Admin screens

#### A) All visit plans (table + calendar)

**API:** `GET /market-plan/all`

**Columns**

| Column | Source |
|---|---|
| Date | `plannedDate` |
| Sales Person | `user.fullName` |
| Route | `route.routeName` |
| Distributor | `distributor.name` |
| Retailers Planned | `retailerCount` |
| Actions | View / Edit / Delete |

**Filters (client-side or extra API calls)**
- By user → `GET /market-plan/user/{userId}`
- By route → `GET /market-plan/route/{routeId}`
- By trader → `GET /market-plan/trader/{traderId}`

#### B) Create / edit plan (admin)

**APIs**
- Create: `POST /market-plan/create`
- Update: `PUT /market-plan/update`
- Delete: `DELETE /market-plan/{planId}`

**Form fields**

| Field | Control | Data source |
|---|---|---|
| Sales Person | User dropdown | Users API |
| Planned Date | Date picker | |
| Route | Searchable dropdown | `GET /routes/get-all` |
| Distributor | Searchable dropdown | Customer/trader API |
| Retailer Count | Number input | |

**Sample create**

```json
{
  "userId": 25,
  "routeId": 12,
  "plannedDate": "2026-06-20",
  "associatedTrader": 88,
  "retailerCount": 15
}
```

### 5.3 Market Expense — Admin screens

#### A) Pending approvals inbox

**API:** `GET /expense/get-all?expenseStatus=PENDING`

Optional filter: `&userId={id}`

**Row actions**
- Approve → `PUT /expense/approve-or-reject?expenseId={id}&status=APPROVED`
- Reject → `PUT /expense/approve-or-reject?expenseId={id}&status=REJECTED`

**Rules**
- Only `ADMIN` / `SALE_HEAD` can approve/reject
- Already processed expenses return `400` (`expense.already.processed.message`)

**List columns**

| Column | Field |
|---|---|
| Date | `expenseDate` |
| Employee | `user.fullName` |
| Type | `expenseType` |
| Amount | `amount` |
| KMs | `kms` (travel only) |
| Route | `route.routeName` |
| Receipt | `imageUrl` (thumbnail link) |
| Status | `expenseStatus` |

#### B) Market visit expense report

**API**

```
GET /expense/market-visit-expense-summary
  ?salesPersonId=25
  &from=2026-06-01
  &to=2026-06-30
```

**UI controls**
- Sales person selector (required)
- Date range picker (`from`, `to` as `yyyy-MM-dd`)
- Export to CSV button (client-side from response)

**Table columns** — match `MarketVisitExpenseDTO` fields.

**Footer row** — sum `grandTotal` across visible dates client-side.

#### C) Expense configuration (settings)

**APIs:** `/api/v2/mill-mitra/features/expense-config`

Admin must configure each salesperson before reports work.

| Column | Field |
|---|---|
| Sales Person | `userName` |
| Rate / KM | `ratePerKm` |
| Daily Allowance | `dailyAllowance` |
| Actions | Edit / Delete |

---

## 6) APK (Broker App) implementation

### 6.1 Navigation (suggested)

```
Home
├── My Visit Plans
│   ├── Today's plan
│   ├── Calendar view
│   └── + New Plan
├── Expenses
│   ├── Submit Expense
│   ├── My Claims (pending / approved)
│   └── Summary card
└── (existing) Visits / Attendance
```

### 6.2 Visit Plan — APK screens

#### A) My plans list

**API:** `GET /market-plan/user/current`

**Optional calendar filter:** `GET /market-plan/date-range?startDate=2026-06-01&endDate=2026-06-30`

> `date-range` uses the **logged-in user** only (not `userId` param).

**Card layout**

```
┌─────────────────────────────────────┐
│ 20 Jun 2026                         │
│ Route: JHUNSI/HANUMANGANJ           │
│ Distributor: ABC Traders            │
│ Retailers: 15 planned               │
│                    [View] [Edit]    │
└─────────────────────────────────────┘
```

#### B) Create / edit plan

**APIs**
- Create: `POST /market-plan/create`
- Update: `PUT /market-plan/update` (include `id`)
- Delete: `DELETE /market-plan/{planId}`

**Form**

| Field | APK control |
|---|---|
| Date | Date picker → `plannedDate` |
| Route | Picker from `/routes/get-all` |
| Distributor | Picker from trader/customer list |
| Retailer count | Stepper / number field |

**Important:** Pass `userId` = logged-in user's ID on create (backend does not auto-set from token).

```json
{
  "userId": 25,
  "routeId": 12,
  "plannedDate": "2026-06-20",
  "associatedTrader": 88,
  "retailerCount": 15
}
```

#### C) Day workflow (visit plan → execution)

```
Morning  → View today's plan (filter plannedDate = today)
         → Check-in attendance
During   → Record retailer visits (Visit API)
Evening  → Submit TRAVEL_CONVEYANCE expense with kms
         → Check-out attendance
```

### 6.3 Market Expense — APK screens

#### A) Expense dashboard

**API:** `GET /expense/get-summary`

**Response — `ExpenseSummary`**

```json
{
  "totalExpenses": 12500.00,
  "pendingReimbursement": 3200.00,
  "reimbursed": 9300.00,
  "expenses": [
    { "expenseType": "TRAVEL_CONVEYANCE", "amount": 1500.00 },
    { "expenseType": "MEALS_ENTERTAINMENT", "amount": 800.00 }
  ]
}
```

**UI:** 3 summary cards + pending breakdown by type.

#### B) Submit expense form

**API:** `POST /expense/create`

**Common fields (all types)**

| Field | Control |
|---|---|
| Date | `expenseDate` |
| Type | `expenseType` picker |
| Amount | `amount` |
| Remarks | `remarks` |
| Bill photo | Upload → set `imageUrl` |

**Additional fields when type = `TRAVEL_CONVEYANCE`**

| Field | Control |
|---|---|
| Mode of travel | `modeOfTravel` picker |
| KMs | `kms` number input |
| Visit (optional) | Link to today's visit → `visitId` for route auto-match |

**Sample travel expense**

```json
{
  "expenseDate": "2026-06-15",
  "expenseType": "TRAVEL_CONVEYANCE",
  "amount": 382.50,
  "modeOfTravel": "TWO_WHEELER",
  "kms": 45,
  "visitId": 301,
  "remarks": "Market visit - Jhunsi route",
  "imageUrl": "https://cdn.example.com/bills/abc.jpg"
}
```

> `userId` is set server-side from JWT — do not send on create.

#### C) My expenses list

**API:** `GET /expense/get-all`

APK user automatically sees **own expenses only**. Optional filter: `?expenseStatus=PENDING`.

**Status badges:** `PENDING` / `APPROVED` / `REJECTED`

**Edit:** `PUT /expense/update` — only allow when `expenseStatus === PENDING`.

#### D) Offline / validation tips (APK)

- Block expense submit if `amount` is null or ≤ 0
- For travel: require `kms` and `modeOfTravel`
- Show resolved `route.routeName` in response after create
- If route is null, prompt user to complete a visit first or pick route manually via `routeId`

---

## 7) Supporting APIs (dropdowns)

| Need | API |
|---|---|
| Routes list | `GET /api/v2/mill-mitra/features/routes/get-all` |
| Route detail | `GET /api/v2/mill-mitra/features/routes/get/{id}` |
| Visits (today) | Visit controller `/visit/...` |
| Attendance | `/attendance/...` |
| Distributors | Customer/trader contact APIs |

See also: [`docs/features/Routes.md`](./Routes.md)

---

## 8) Error handling

| Scenario | Message key | HTTP |
|---|---|---|
| Plan not found | `global.entity.not.found.message` | 404 |
| Invalid update (no plan id) | `global.not.valid.request.message` | 400 |
| Expense not found | `global.entity.not.found.message` | 404 |
| Approve/reject unauthorized | `global.access.denied.message` | 403 |
| Expense already processed | `expense.already.processed.message` | 400 |
| Expense config missing (report) | `Expense configuration not found for user: {id}` | 404 |
| Expense config duplicate | `expense.config.already.exists.message` | 400 |
| Date range invalid (plan) | `Start date must be before end date` | 400 |

---

## 9) TypeScript interfaces (suggested)

```typescript
interface MarketPlanRequest {
  id?: number;
  userId?: number;
  routeId?: number;
  plannedDate?: string; // yyyy-MM-dd
  associatedTrader?: number;
  retailerCount?: number;
}

interface MarketPlanResponse {
  id: number;
  plannedDate: string;
  user?: { id: number; fullName: string };
  route?: { id: number; routeName: string; areaCovered?: string };
  distributor?: { id: number; name: string };
  retailerCount?: number;
  createdAt?: string;
}

interface ExpenseRequest {
  id?: number;
  expenseDate?: string;
  expenseType?: ExpenseType;
  amount?: number;
  remarks?: string;
  imageUrl?: string;
  modeOfTravel?: ModeOfTravel;
  kms?: number;
  routeId?: number;
  visitId?: number;
}

interface ExpenseResponse {
  id: number;
  userId: number;
  expenseDate: string;
  expenseType: ExpenseType;
  expenseStatus: ExpenseStatus;
  amount: number;
  remarks?: string;
  imageUrl?: string;
  modeOfTravel?: ModeOfTravel;
  kms?: number;
  user?: { id: number; fullName: string };
  route?: { id: number; routeName: string };
}

interface MarketVisitExpenseRow {
  date: string;
  checkInTime?: string;
  checkOutTime?: string;
  marketHours?: string;
  visitHours?: string;
  route?: { routeName: string };
  modeOfTravel?: string;
  kms?: number;
  ratePerKm?: number;
  total?: number;
  dailyAllowance?: number;
  grandTotal?: number;
}

type ExpenseType =
  | 'TRAVEL_CONVEYANCE'
  | 'MEALS_ENTERTAINMENT'
  | 'MATERIALS_SUPPLIES'
  | 'LABOUR_CHARGES'
  | 'EQUIPMENT_RENTAL'
  | 'OTHER_EXPENSES';

type ExpenseStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

type ModeOfTravel = 'TWO_WHEELER' | 'FOUR_WHEELER' | 'PUBLIC_TRANSPORT';
```

---

## 10) API quick reference

### Visit Plan

```
POST   /api/v2/mill-mitra/features/market-plan/create
PUT    /api/v2/mill-mitra/features/market-plan/update
DELETE /api/v2/mill-mitra/features/market-plan/{planId}
GET    /api/v2/mill-mitra/features/market-plan/{planId}
GET    /api/v2/mill-mitra/features/market-plan/user/current          ← APK
GET    /api/v2/mill-mitra/features/market-plan/user/{userId}         ← Admin
GET    /api/v2/mill-mitra/features/market-plan/all                   ← Admin
GET    /api/v2/mill-mitra/features/market-plan/route/{routeId}
GET    /api/v2/mill-mitra/features/market-plan/trader/{traderId}
GET    /api/v2/mill-mitra/features/market-plan/date-range            ← APK
```

### Market Expense

```
POST   /api/v2/mill-mitra/features/expense/create                    ← APK
PUT    /api/v2/mill-mitra/features/expense/update                    ← APK
PUT    /api/v2/mill-mitra/features/expense/approve-or-reject         ← Admin
GET    /api/v2/mill-mitra/features/expense/get-all
GET    /api/v2/mill-mitra/features/expense/get-summary               ← APK
GET    /api/v2/mill-mitra/features/expense/market-visit-expense-summary ← Admin
```

### Expense Configuration (Admin)

```
POST   /api/v2/mill-mitra/features/expense-config
PUT    /api/v2/mill-mitra/features/expense-config
GET    /api/v2/mill-mitra/features/expense-config/user/{userId}
GET    /api/v2/mill-mitra/features/expense-config/{id}
GET    /api/v2/mill-mitra/features/expense-config
DELETE /api/v2/mill-mitra/features/expense-config/{id}
```

---

## 11) QA checklist

### Visit Plan
- [ ] APK: create plan with `userId` = logged-in user
- [ ] APK: `user/current` returns only own plans
- [ ] Admin: `all` returns every active plan
- [ ] Admin: create plan on behalf of another salesperson
- [ ] Route & distributor objects populated in response
- [ ] Soft delete removes plan from lists

### Market Expense
- [ ] APK: create expense → status `PENDING`
- [ ] APK: non-admin cannot approve own expense
- [ ] Admin: approve then reject same expense → second action fails
- [ ] Travel expense auto-resolves `route` from `visitId`
- [ ] `get-summary` shows correct pending vs approved totals
- [ ] Admin report requires expense config; returns 404 if missing
- [ ] Report row appears only when attendance exists for date
- [ ] `grandTotal` = `(kms × ratePerKm) + dailyAllowance`

### Expense Configuration
- [ ] One config per user enforced
- [ ] Update changes rate/DA used in next report calculation

---

## 12) Telemetry

| Feature ID | Endpoint |
|---|---|
| `MARKET_PLAN_CREATE` | POST `/market-plan/create` |
| `MARKET_PLAN_UPDATE` | PUT `/market-plan/update` |
| `MARKET_PLAN_DELETE` | DELETE `/market-plan/{planId}` |
| `EXPENSE_CREATE` | POST `/expense/create` |
| `EXPENSE_UPDATE` | PUT `/expense/update` |
| `EXPENSE_APPROVE_REJECT` | PUT `/expense/approve-or-reject` |
