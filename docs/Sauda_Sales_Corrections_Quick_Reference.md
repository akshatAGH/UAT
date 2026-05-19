# Sauda Sales Corrections - Quick Reference

## 🎯 What's New?

Controlled corrections for committed sales deals. Only **SCHEDULED** deals can be edited.

---

## 🔐 The Guard

```
assertSaudaEditable(PurchaseOrderInformation poi)
↓
Check: poi.linkedProductSaudaResponse.status == SCHEDULED
↓
Not SCHEDULED? → 403 Forbidden
SCHEDULED? → Proceed with edit
```

---

## 📍 Endpoints Map

### Direct Sauda (v1)
```
PUT  /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit
     • Full header correction (party, location, billing)
     • Guard: ✓ Sync: ✓

PUT  /api/v1/mill-mitra/dispatch/purchase-order/{id}/billing-edit
     • Billing-only correction (amounts, discounts, tax)
     • Guard: ✓ Sync: ✗

POST /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/add
     • Append product line
     • Guard: ✓ Sync: ✗

PUT  /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{itemId}/edit
     • Correct product (qty, price, freight)
     • Guard: ✓ Sync: ✗

PUT  /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{itemId}/remove
     • Soft delete product
     • Guard: ✓ Sync: ✗
```

### Open Sauda (v2)
```
PUT  /api/v2/mill-mitra/features/open-sauda/{id}/edit
PUT  /api/v2/mill-mitra/features/open-sauda/{id}/products/add
PUT  /api/v2/mill-mitra/features/open-sauda/{id}/products/{itemId}/edit
PUT  /api/v2/mill-mitra/features/open-sauda/{id}/products/{itemId}/remove

[Same guard applied to all]
```

---

## 📋 Required Headers

```
Authorization: Bearer {{jwt_token}}
Process_language: en|hi
Content-Type: application/json
```

---

## 🔴 Error Response (Guard Failure)

```http
HTTP/1.1 403 Forbidden

{
  "status": 403,
  "message": "This sauda cannot be edited. Only SCHEDULED deals accept corrections.",
  "data": null
}
```

---

## 🟢 Success Response

```http
HTTP/1.1 200 OK

{
  "status": 200,
  "message": "success",
  "data": {
    "id": 1001,
    "purchaseOrderNumber": "PO-2605-001",
    "brokerId": 1,
    "customerId": 2,
    ...
  }
}
```

---

## 📝 Common Edits

### Correct Party Name
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/edit
{
  "contactName": "John Doe",
  "supplierName": "New Supplier Ltd"
}
```

### Correct Quantity
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/products/101/edit
{
  "quantityPerBag": 120
}
```

### Correct Price
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/products/101/edit
{
  "unitPricePerQuintal": 2600.00
}
```

### Correct Delivery Address
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/edit
{
  "address": "456 New Street",
  "regionId": 6
}
```

### Correct Total Amount
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/billing-edit
{
  "billingAmount": 52000.00,
  "gst": 5200.00,
  "totalAmount": 64200.00
}
```

---

## 🔄 Auto-Calculations

When editing product quantity:
- **If BAG provided** → QUINTAL auto-calculated
- **If QUINTAL provided** → BAG auto-calculated
- Uses ProductBagMapping bagWeight and noPerUnit

Example:
```json
PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/products/101/edit
{
  "quantityPerBag": 100
}
// Response auto-includes quantityPerQuintal calculated from bagWeight
```

---

## 🧪 Test Checklist

- [ ] Get JWT token: `POST /api/v1/mill-mitra/auth/login`
- [ ] List deals: `GET /api/v1/mill-mitra/dispatch/get-pending-sauda`
- [ ] Pick a SCHEDULED sauda
- [ ] Edit header → 200 OK
- [ ] Edit billing → 200 OK
- [ ] Add product → 200 OK
- [ ] Edit product → 200 OK
- [ ] Remove product → 200 OK
- [ ] Change status to DISPATCHED (manually in DB)
- [ ] Try edit → 403 Forbidden ✓

---

## 📁 Collection & Docs

| File | Purpose |
|------|---------|
| `Sauda_Sales_Corrections_2026-05-17.postman_collection.json` | Import into Postman |
| `Sauda_Sales_Corrections_Implementation_Guide.md` | Full documentation |
| `SAUDA_CORRECTIONS_TECHNICAL_SUMMARY.md` | Code reference |
| `Sauda_Sales_Corrections_Quick_Reference.md` | This file |

---

## 🚀 Client Implementation

### JavaScript/React
```javascript
// Check if deal is editable
function isDealEditable(deal) {
  return deal.status === 'SCHEDULED';
}

// Show edit button only if editable
{isDealEditable(deal) && <button onClick={editDeal}>Edit</button>}

// Handle 403 error gracefully
fetch(url, { method: 'PUT', ... })
  .then(r => {
    if (!r.ok && r.status === 403) {
      alert('This deal is no longer editable.');
      return;
    }
    return r.json();
  })
  .then(data => updateUI(data))
  .catch(err => console.error(err));
```

### Python Requests
```python
import requests

headers = {
    'Authorization': f'Bearer {token}',
    'Process_language': 'en',
    'Content-Type': 'application/json'
}

payload = {
    'contactName': 'Updated Name',
    'quantityPerBag': 120
}

r = requests.put(
    f'{base_url}/api/v1/mill-mitra/dispatch/purchase-order/{id}/edit',
    json=payload,
    headers=headers
)

if r.status_code == 403:
    print("Deal is not editable (not SCHEDULED)")
elif r.status_code == 200:
    print("✓ Deal updated:", r.json()['data'])
else:
    print(f"Error: {r.status_code}")
```

---

## 💡 Key Points

✅ **Editability Status:** Only SCHEDULED deals can be edited
✅ **Partial Updates:** Omit fields to keep existing values
✅ **Soft Deletes:** Removed products set deleted=true (audit trail preserved)
✅ **Auto-Sync:** Party changes sync to ProductSaudaResponse on header edit
✅ **i18n:** Messages support English (en) and Hindi (hi)
✅ **Backward Compatible:** No breaking changes to existing flows
✅ **Audit Trail:** All changes tracked via createdBy/updatedBy + Envers

---

## ⚠️ Watch Out

❌ Don't hard-delete products (always soft delete)
❌ Don't edit when status ≠ SCHEDULED (will get 403)
❌ Don't forget Process_language header
❌ Don't assume brokerId/customerId are always set
❌ Don't modify locked fields (use correct endpoint)

---

## 📞 Common Issues

### "This sauda cannot be edited"
→ Check deal status. Must be SCHEDULED.
→ Verify correct purchase_order_id.

### "Sauda product item not found"
→ Check correct sauda_item_id.
→ Verify product not already deleted.

### "Unauthorized" (401)
→ JWT token expired. Re-login.
→ Check Authorization header format: `Bearer {token}`

### "Invalid quantity conversion"
→ ProductBagMapping not found.
→ Verify productId is correct.

---

## 📊 Response Flow

```
Request with Guard
       ↓
Fetch PurchaseOrderInformation
       ↓
Fetch ProductSaudaResponse (guard check)
       ↓
Status == SCHEDULED?
       ├─ NO  → ExecutionNotAllowException → 403
       └─ YES → Continue with business logic
              ↓
          Apply updates
              ↓
          [If header edit] Sync ProductSaudaResponse
              ↓
          Save to DB
              ↓
          Return 200 with updated DTO
```

---

## 🎓 Examples

**Scenario:** Broker requests qty and price adjustment after deal committed

1. Deal Status: SCHEDULED ✓
2. Call: `PUT .../purchase-order/1001/products/101/edit`
3. Body: `{ "quantityPerBag": 120, "unitPricePerQuintal": 2600 }`
4. Response: 200 OK

**Scenario:** Attempt edit on dispatched deal

1. Deal Status: DISPATCHED ✗
2. Call: `PUT .../purchase-order/1001/products/101/edit`
3. Response: 403 Forbidden
4. Message: "This sauda cannot be edited..."

---

**Version:** 1.0
**Last Updated:** May 17, 2026
**Status:** Production Ready


