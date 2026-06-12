# Sales Sauda Hide / Unhide — UI Implementation Guide

## Overview

ADMIN users can hide a sales sauda so it disappears from all normal listings, reports, and detail views. Hidden saudas can be viewed again by passing `hidden=true` on the get-all request, or restored with the unhide endpoint.

This mirrors the **purchase sauda hide** feature, with one UI difference:

| Area | Purchase | Sales |
|------|----------|-------|
| Hide / Unhide | `PATCH /sauda/{id}/visibility` | `PATCH /dispatch/product-request/{id}/visibility` |
| List hidden only | `GET /sauda/hidden-list` | `GET /dispatch/product-request/hidden-list` |
| Include hidden in main list | Not supported on get-all | `GET /dispatch/product-request/get-all?hidden=true` |

**Applies to:** Sales module — `/api/v1/mill-mitra/dispatch`

**Role required for hide/unhide:** `ADMIN` only

**Date:** June 10, 2026

---

## Required Headers

All v1 endpoints require:

```http
Authorization: Bearer <JWT_TOKEN>
Process_language: en
```

Use `Process_language: hi` for Hindi messages.

---

## Endpoints Summary

| Method | Endpoint | Role | Purpose |
|--------|----------|------|---------|
| `GET` | `/dispatch/product-request/get-all` | Any authenticated | List sales requests for a date (visible only by default) |
| `GET` | `/dispatch/product-request/get-all?hidden=true` | Any authenticated | List visible **and** hidden sales requests for a date |
| `GET` | `/dispatch/get-pending-sauda` | Any authenticated | Paginated pending sauda list (visible only by default) |
| `GET` | `/dispatch/get-pending-sauda?hidden=true` | Any authenticated | Pending sauda list including hidden records |
| `GET` | `/dispatch/sauda-status/report` | Any authenticated | Sauda status report (visible only by default) |
| `GET` | `/dispatch/sauda-status/report?hidden=true` | Any authenticated | Status report including hidden records |
| `PATCH` | `/dispatch/product-request/{id}/visibility?hidden=true` | ADMIN | Hide a sales sauda |
| `PATCH` | `/dispatch/product-request/{id}/visibility?hidden=false` | ADMIN | Unhide a sales sauda |
| `GET` | `/dispatch/product-request/hidden-list` | ADMIN | List all hidden sales saudas |

`{id}` = `ProductSaudaResponse` database primary key (not `productSaudaId` string).

---

## cURL Examples

Replace placeholders:

- `<BASE_URL>` — e.g. `http://localhost:8080` or your UAT/prod host
- `<JWT_TOKEN>` — valid Bearer token
- `<PRODUCT_SAUDA_RESPONSE_ID>` — numeric DB id from list response `data[].id`
- `<REQUEST_DATE>` — `yyyy-MM-dd'T'HH:mm:ss.SSS` in `Asia/Kolkata`

### 1. Get all sales requests (visible only — default)

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/product-request/get-all?requestDate=2026-06-10T00:00:00.000" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 2. Get all sales requests including hidden ones

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/product-request/get-all?requestDate=2026-06-10T00:00:00.000&hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 3. Hide a sales sauda

```bash
curl -X PATCH "<BASE_URL>/api/v1/mill-mitra/dispatch/product-request/<PRODUCT_SAUDA_RESPONSE_ID>/visibility?hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 4. Unhide a sales sauda

```bash
curl -X PATCH "<BASE_URL>/api/v1/mill-mitra/dispatch/product-request/<PRODUCT_SAUDA_RESPONSE_ID>/visibility?hidden=false" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 5. List all hidden sales saudas (ADMIN)

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/product-request/hidden-list" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 6. Get pending sauda (visible only — default)

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/get-pending-sauda?millId=&fromDate=2026-06-10T00:00:00&toDate=2026-06-10T23:59:59&page=0&size=10&search=" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 7. Get pending sauda including hidden

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/get-pending-sauda?millId=&fromDate=2026-06-10T00:00:00&toDate=2026-06-10T23:59:59&page=0&size=10&search=&hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 8. Sauda status report (visible only — default)

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/sauda-status/report?fromDate=2026-06-10T00:00:00&toDate=2026-06-10T23:59:59&search=" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### 9. Sauda status report including hidden

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/dispatch/sauda-status/report?fromDate=2026-06-10T00:00:00&toDate=2026-06-10T23:59:59&search=&hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

**Production example (shyamagrobe):**

```bash
curl -X GET "https://shyamagrobe.millmitra.com/api/v1/mill-mitra/dispatch/get-pending-sauda?millId=&fromDate=2026-06-10T00:00:00&toDate=2026-06-10T23:59:59&page=0&size=10&search=&hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"

curl -X GET "https://shyamagrobe.millmitra.com/api/v1/mill-mitra/dispatch/sauda-status/report?fromDate=2026-06-10T00:00:00&toDate=2026-06-10T23:59:59&search=&hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

---

## Purchase reference (for parity)

### Hide purchase sauda

```bash
curl -X PATCH "<BASE_URL>/api/v1/mill-mitra/sauda/<SAUDA_BOOK_ID>/visibility?hidden=true" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### Unhide purchase sauda

```bash
curl -X PATCH "<BASE_URL>/api/v1/mill-mitra/sauda/<SAUDA_BOOK_ID>/visibility?hidden=false" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

### List hidden purchase saudas

```bash
curl -X GET "<BASE_URL>/api/v1/mill-mitra/sauda/hidden-list" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Process_language: en"
```

`{SAUDA_BOOK_ID}` = `SaudaBook` database primary key.

---

## Response Shapes

### Get all (`GET /product-request/get-all`)

```json
{
  "status": 200,
  "message": "Success",
  "data": [
    {
      "id": 456,
      "productSaudaId": "SS-2606-001",
      "officerStatus": "SCHEDULED",
      "supplierStatus": "COMMIT",
      "deliveryType": "FOR",
      "hidden": false,
      "directDispatch": false,
      "directRequest": false,
      "broker": { "id": 1, "name": "Broker Name" },
      "customer": { "id": 2, "name": "Customer Name" },
      "product": { "id": 10, "product": { "name": "Atta 50kg" } },
      "purchaseOrderInformation": {
        "id": 789,
        "purchaseOrderNumber": "PO-2606-001"
      },
      "createdAt": "2026-06-10T10:30:00.000",
      "updatedAt": "2026-06-10T11:00:00.000"
    }
  ]
}
```

When `hidden=true` is passed on get-all, rows with `"hidden": true` are included in the same array alongside visible rows.

### Toggle visibility (`PATCH /product-request/{id}/visibility`)

```json
{
  "status": 200,
  "message": "Success",
  "data": {
    "id": 456,
    "hidden": true
  }
}
```

Unhide returns `"hidden": false`.

### Hidden list (`GET /product-request/hidden-list`)

```json
{
  "status": 200,
  "message": "Success",
  "data": [
    {
      "id": 456,
      "productSaudaId": "SS-2606-001",
      "hidden": true,
      "officerStatus": "SCHEDULED"
    }
  ]
}
```

---

## Error Responses

### 403 — Non-ADMIN calls hide/unhide or hidden-list

```json
{
  "status": 403,
  "message": "User is not allowed to perform this action",
  "data": null
}
```

### 404 — Invalid `ProductSaudaResponse` id

```json
{
  "status": 404,
  "message": "Record not found",
  "data": null
}
```

### 401 — Missing or invalid token

```json
{
  "status": 401,
  "message": "Unauthorized",
  "data": null
}
```

---

## UI Implementation

### 1. Who sees what

| User | Default list | Show hidden toggle | Hide / Unhide actions |
|------|--------------|--------------------|-----------------------|
| ADMIN | Visible only | Yes — "Show hidden" checkbox or filter | Yes — row action menu |
| All other roles | Visible only | No | No |

Hidden saudas must **not** appear in:

- Sales request list (default get-all)
- Sales head report lists
- Pending sauda screens
- Dispatch / PO detail when loaded by normal APIs

They **do** appear when ADMIN enables "Show hidden" on get-all, or on the dedicated hidden-list screen.

### 2. Recommended screens

#### A. Pending sauda screen (`get-pending-sauda`)

**Default load:**

```
GET /dispatch/get-pending-sauda?fromDate={from}&toDate={to}&page=0&size=10
```

**When ADMIN toggles "Show hidden":**

```
GET /dispatch/get-pending-sauda?fromDate={from}&toDate={to}&page=0&size=10&hidden=true
```

- Each item returns `hidden: true/false` on `ProductSaudaResponseDTO`
- Unhide uses `productSaudaResponse.id` (top-level `id` in paginated response)
- Hide/Unhide action: `PATCH /dispatch/product-request/{id}/visibility?hidden=true|false`

#### B. Sauda status report screen (`sauda-status/report`)

**Default load:**

```
GET /dispatch/sauda-status/report?fromDate={from}&toDate={to}
```

**When ADMIN toggles "Show hidden":**

```
GET /dispatch/sauda-status/report?fromDate={from}&toDate={to}&hidden=true
```

- Each report row returns `hidden: true/false` on `PurchaseOrderInformationDTO`
- Unhide uses `productSaudaResponseId` from the report row (not POI `id`)

#### C. Sales request list (existing screen)

**Default load:**

```
GET /dispatch/product-request/get-all?requestDate={selectedDate}
```

**When ADMIN toggles "Show hidden":**

```
GET /dispatch/product-request/get-all?requestDate={selectedDate}&hidden=true
```

**UI behaviour:**

- Add ADMIN-only toggle: **"Include hidden saudas"**
- When `hidden=true` on a row, show a **"Hidden"** badge (grey/red)
- Do not show hide action on already-hidden rows; show **Unhide** instead

#### D. Hidden saudas management (ADMIN — optional dedicated screen)

**Load:**

```
GET /dispatch/product-request/hidden-list
```

**UI behaviour:**

- Table of all hidden sales saudas (any date)
- Each row: `productSaudaId`, party name, status, hidden date (`updatedAt`)
- Primary action: **Unhide** → `PATCH .../visibility?hidden=false`
- After unhide, remove row from table and show success toast

#### E. Row actions (ADMIN only)

On each sales request row (list or detail):

| Action | API |
|--------|-----|
| Hide | `PATCH /dispatch/product-request/{id}/visibility?hidden=true` |
| Unhide | `PATCH /dispatch/product-request/{id}/visibility?hidden=false` |

**Confirm dialog before hide:**

> "This sauda will be hidden from all users and reports. You can restore it later from Hidden Saudas or by enabling Show hidden."

Use `id` from list item (`data[].id`), not `productSaudaId`.

### 3. State flow

```mermaid
stateDiagram-v2
    [*] --> Visible
    Visible --> Hidden: ADMIN hide
    Hidden --> Visible: ADMIN unhide
    Hidden --> Hidden: Normal get-all (hidden=false)
    Visible --> Visible: Normal get-all
    Hidden --> VisibleInList: ADMIN get-all?hidden=true
    VisibleInList --> Hidden: ADMIN hide again
```

### 4. Frontend pseudo-code

```javascript
const [includeHidden, setIncludeHidden] = useState(false);
const isAdmin = user.roles.includes('ADMIN');

async function loadSalesRequests(date) {
  const params = new URLSearchParams({
    requestDate: formatDate(date), // yyyy-MM-dd'T'HH:mm:ss.SSS
  });
  if (isAdmin && includeHidden) {
    params.set('hidden', 'true');
  }

  const res = await fetch(
    `/api/v1/mill-mitra/dispatch/product-request/get-all?${params}`,
    { headers: { Authorization: `Bearer ${token}`, Process_language: 'en' } }
  );
  return res.json();
}

async function toggleVisibility(productSaudaResponseId, hide) {
  await fetch(
    `/api/v1/mill-mitra/dispatch/product-request/${productSaudaResponseId}/visibility?hidden=${hide}`,
    { method: 'PATCH', headers: { Authorization: `Bearer ${token}`, Process_language: 'en' } }
  );
  await loadSalesRequests(selectedDate);
}
```

### 5. Visual design suggestions

| Element | Suggestion |
|---------|------------|
| Hidden badge | `Hidden` chip — `background: #6B7280`, text white |
| Hide button | Destructive secondary — icon: eye-off |
| Unhide button | Primary outline — icon: eye |
| Show hidden toggle | ADMIN settings bar — switch + label "Include hidden" |
| Hidden-only page | Separate nav item under Sales → "Hidden Saudas" (ADMIN) |

### 6. After hide / unhide

1. Call visibility PATCH
2. On `status: 200`, refresh current list
3. If on hidden-list page and user unhid, remove item from local state
4. Show toast: "Sauda hidden successfully" / "Sauda restored successfully"

### 7. What gets hidden (backend cascade)

Hiding one sales sauda also hides linked records:

- `ProductSaudaResponse`
- `PurchaseOrderInformation`
- `DispatchDelivery`

UI does not need separate calls for PO or dispatch — one visibility PATCH is enough.

---

## Testing Checklist

- [ ] ADMIN can hide a sauda from list row action
- [ ] Hidden sauda disappears from default get-all
- [ ] ADMIN sees hidden sauda when `hidden=true` on get-all
- [ ] Hidden rows show `hidden: true` in response
- [ ] ADMIN can unhide from list (with show hidden on) or hidden-list page
- [ ] Non-ADMIN gets 403 on hide/unhide/hidden-list
- [ ] Invalid id returns 404
- [ ] Hidden sauda does not appear on sales head report list
- [ ] After unhide, sauda reappears in normal get-all
- [ ] `get-pending-sauda` excludes hidden by default; includes them when `hidden=true`
- [ ] `sauda-status/report` excludes hidden by default; includes them when `hidden=true`
- [ ] Pending sauda rows expose `hidden` flag; report rows expose `hidden` on POI DTO
- [ ] Unhide from report uses `productSaudaResponseId`; unhide from pending list uses top-level `id`

---

## Notes

- `requestDate` on get-all filters by **creation date** of the sauda (same as existing behaviour).
- `hidden-list` returns **all** hidden saudas regardless of date.
- Purchase hide uses `SaudaBook.id`; sales hide uses `ProductSaudaResponse.id` — do not mix these IDs in the UI.
- Date format must match existing sales APIs: `yyyy-MM-dd'T'HH:mm:ss.SSS` (Asia/Kolkata).
