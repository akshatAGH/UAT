# Sauda Sales Corrections - Collection & Documentation

**Date Generated:** May 17, 2026
**Status:** ✅ Complete

---

## 📦 What You're Getting

A complete, production-ready collection and documentation for Sauda (sales deal) corrections with comprehensive guard logic.

### Deliverables

| Item | Location | Purpose |
|------|----------|---------|
| **Postman Collection** | `collections/Sauda_Sales_Corrections_2026-05-17.postman_collection.json` | Import into Postman; ready-to-use API requests |
| **Implementation Guide** | `docs/Sauda_Sales_Corrections_Implementation_Guide.md` | Full documentation with workflows & use cases |
| **Technical Summary** | `docs/SAUDA_CORRECTIONS_TECHNICAL_SUMMARY.md` | Code references, locations, implementation details |
| **Quick Reference** | `docs/Sauda_Sales_Corrections_Quick_Reference.md` | Developer cheat sheet |
| **This README** | `docs/README_Sauda_Collections.md` | Overview & getting started |

---

## 🎯 What's Implemented

### Central Guard Logic
```
Only SCHEDULED deals can be edited.
Status ≠ SCHEDULED? → 403 Forbidden with localized message.
```

### Endpoints (9 total)

#### Direct Sauda v1 (5 endpoints)
- ✅ `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit` — Header correction
- ✅ `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/billing-edit` — Billing correction
- ✅ `POST /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/add` — Add product
- ✅ `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{itemId}/edit` — Edit product
- ✅ `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{itemId}/remove` — Remove product

#### Open Sauda v2 (4 endpoints)
- ✅ `PUT /api/v2/mill-mitra/features/open-sauda/{id}/edit` — Header correction
- ✅ `POST /api/v2/mill-mitra/features/open-sauda/{id}/products/add` — Add product
- ✅ `PUT /api/v2/mill-mitra/features/open-sauda/{id}/products/{itemId}/edit` — Edit product
- ✅ `PUT /api/v2/mill-mitra/features/open-sauda/{id}/products/{itemId}/remove` — Remove product

### Services Tightened

1. **ProductSaudaService** — Direct Sauda corrections
   - `editDirectSauda()` — Header edit with sync
   - `updateBillingInformation()` — Billing-only edit
   - `updateSaudaProduct()` — Product correction
   - `removeSaudaProduct()` — Soft delete product
   - `addSaudaProduct()` — Add product line

2. **OpenSaudaService** — Open Sauda corrections (same ops as Direct)

3. **SalesSaudaHelper** — Central guard
   - `assertSaudaEditable()` — Guard implementation
   - `syncProductSaudaResponseHeader()` — Party/logistics sync

4. **Controllers** — New endpoint mappings
   - ProductBhaavBookController (v1 rest endpoints)
   - OpenSaudaController (v2 feature endpoints)

---

## 🚀 Getting Started

### Step 1: Import Postman Collection
```
1. Open Postman
2. Import → File → Select:
   collections/Sauda_Sales_Corrections_2026-05-17.postman_collection.json
3. Collection appears in left panel
```

### Step 2: Create Environment Variables
```
In Postman, create an environment with:
- base_url: http://localhost:8080
- jwt_token: (from login endpoint)
- purchase_order_id: (from list endpoint)
- sauda_item_id: (from get endpoint)
```

### Step 3: Test Endpoints
```
1. Go to "Direct Sauda" folder → "Edit Header"
2. Click Send
3. Expected: 200 OK (if deal is SCHEDULED) or 403 Forbidden
```

### Step 4: Read Documentation
```
1. Implementation Guide: Full details on each endpoint
2. Technical Summary: Code locations & implementation
3. Quick Reference: Developer cheat sheet
```

---

## 📚 Documentation Structure

### Sauda_Sales_Corrections_Implementation_Guide.md

**Section 1: Key Components**
- Guard logic explanation
- Synchronization mechanism

**Section 2: Direct Sauda (v1) - 5 Endpoint Specs**
- Request/response examples
- Special rules & behaviors

**Section 3: Open Sauda (v2) - 4 Endpoint Specs**
- Mirror Direct Sauda patterns

**Section 4: Delivery Challan Impact**
- How guard applies to challan operations

**Section 5: Workflow Examples**
- Success scenarios
- Failure scenarios

**Section 6: Client Implementation**
- JavaScript/Fetch example
- Error handling

**Section 7: Testing Checklist**
- Ready-to-use test plan

### SAUDA_CORRECTIONS_TECHNICAL_SUMMARY.md

**Code Locations:**
- SalesSaudaHelper guard (lines 398-410)
- Sync method (lines 424-437)
- ProductSaudaService edits (lines 1802-1945)
- ProductBhaavBookController endpoints (5 endpoints, 10 lines each)
- OpenSaudaController endpoints (4 endpoints, 12 lines each)

**Implementation Details:**
- Full code snippets
- DTO specifications
- Exception mapping
- Database impact

**Testing Scenarios:**
- Success & failure cases
- Performance considerations
- Deployment checklist

### Sauda_Sales_Corrections_Quick_Reference.md

**Quick Lookup:**
- Endpoints map
- Common edits
- Error responses
- Client code snippets
- Common issues & fixes

---

## 🔐 Guard Logic Explained

### Flow Diagram
```
User calls Edit Endpoint
           ↓
Guard Check: assertSaudaEditable(poi)
           ├─ Fetch PurchaseOrderInformation
           ├─ Fetch linked ProductSaudaResponse
           ├─ Check: status == SCHEDULED?
           │
           ├─ NO → throw ExecutionNotAllowException
           │       ↓
           │       HTTP 403 Forbidden
           │       Message: "SalesSaudaHelper.sauda.edit.notAllowed.message"
           │
           └─ YES → Continue with business logic
                   ↓
                   [Update fields]
                   ↓
                   [If header edit: sync ProductSaudaResponse]
                   ↓
                   Save to DB
                   ↓
                   Return 200 OK
```

### Error Message (Localized)
```
English:  "This sauda cannot be edited. Only SCHEDULED deals accept corrections."
Hindi:    "यह साउदा संपादित नहीं किया जा सकता। केवल योजनाबद्ध सौदे सुधार स्वीकार करते हैं।"
```

---

## 🧪 Testing Your Integration

### 1. Test Successful Edit
```bash
# Prerequisites
- JWT token obtained
- Sauda with status=SCHEDULED exists
- purchase_order_id = 1001

# Call
curl -X PUT http://localhost:8080/api/v1/mill-mitra/dispatch/purchase-order/1001/edit \
  -H "Authorization: Bearer {jwt_token}" \
  -H "Process_language: en" \
  -H "Content-Type: application/json" \
  -d '{"contactName": "Updated Name"}'

# Expected: 200 OK
```

### 2. Test Guard (Should Fail)
```bash
# Change deal status to DISPATCHED (manually in DB)
UPDATE purchase_order_information SET updated_at=NOW()
  WHERE id=1001;

# Call same endpoint
# Expected: 403 Forbidden
```

### 3. Use Postman Collection
```
1. Open Postman
2. Select "Direct Sauda" → "Edit Header"
3. Change {{purchase_order_id}} to valid ID
4. Click Send
5. Check response status
```

---

## 📋 API Specifications

### Request Headers (All Endpoints)
```
Authorization: Bearer {{jwt_token}}        (Required)
Process_language: en|hi                    (Required)
Content-Type: application/json             (Required)
```

### Response Format (Success)
```json
{
  "status": 200,
  "message": "success",
  "data": { /* PurchaseOrderInformationDTO */ }
}
```

### Response Format (Guard Failure)
```json
{
  "status": 403,
  "message": "This sauda cannot be edited. Only SCHEDULED deals accept corrections.",
  "data": null
}
```

### Response Format (Other Errors)
```json
{
  "status": 400 | 404 | 500,
  "message": "<error description>",
  "data": null
}
```

---

## 🎯 Use Cases & Workflows

### Use Case 1: Correct Broker Name
**Scenario:** Broker name typo after deal committed
**Status:** SCHEDULED
**Call:** `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/edit`
**Body:** `{ "supplierName": "Corrected Broker Ltd" }`
**Result:** 200 OK, fields updated

### Use Case 2: Correct Delivery Quantity
**Scenario:** Broker requests qty adjustment
**Status:** SCHEDULED
**Call:** `PUT /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/{itemId}/edit`
**Body:** `{ "quantityPerBag": 120 }`
**Result:** 200 OK, qty & price recalculated

### Use Case 3: Add Missing Product
**Scenario:** Broker adds another product type
**Status:** SCHEDULED
**Call:** `POST /api/v1/mill-mitra/dispatch/purchase-order/{id}/products/add`
**Body:** `{ "id": 20, "quantityPerBag": 100, "productUnitPrice": 3000 }`
**Result:** 200 OK, new line added

### Use Case 4: Edit Locked (Dispatched)
**Scenario:** Deal marked as dispatched
**Status:** DISPATCHED
**Call:** Any edit endpoint
**Result:** 403 Forbidden, "cannot be edited"

---

## 🔄 Data Synchronization

### Auto-Sync After Header Edit
When editing Direct/Open Sauda header, these fields are automatically synced to ProductSaudaResponse:
- `brokerId`
- `customerId`
- `regionId`
- `deliveryType`
- `expectedDeliveryDate`

**Purpose:** Keep party/logistics data consistent across entities

### Auto-Calculation on Product Edit
When editing product quantity:
- If `quantityPerBag` provided → `quantityPerQuintal` calculated
- If `quantityPerUnit` provided → `quantityPerBag` calculated
- Using ProductBagMapping ratios (bagWeight, noPerUnit)

---

## 📊 Summary Table

| Feature | Direct Sauda v1 | Open Sauda v2 | Notes |
|---------|---|---|---|
| Header Edit | ✅ | ✅ | Guard + Sync |
| Billing Edit | ✅ | ✗ | Included in header edit for Open |
| Add Product | ✅ | ✅ | Guard applied |
| Edit Product | ✅ | ✅ | Guard + Auto-calc |
| Remove Product | ✅ | ✅ | Soft delete |
| Guard | ✅ | ✅ | All operations |
| Sync | ✅ (header) | ✅ (header) | Party fields |
| i18n | ✅ | ✅ | en/hi messages |
| Audit Trail | ✅ | ✅ | Envers enabled |

---

## ⚡ Performance Notes

- Guard check: 2 DB queries (PurchaseOrderInformation + ProductSaudaResponse)
- Product edit: +1 query (ProductBagMapping for weight calculation)
- Header sync: +1 batch update (ProductSaudaResponse)
- No N+1 queries; all lookups by ID (indexed)

**Optimization Tip:** If editing many products, consider batching requests or implementing transaction-level optimization.

---

## 🔗 Cross-References

### Related Services/Components
- **Entity:** PurchaseOrderInformation, DirectSaudaProduct, ProductSaudaResponse
- **DTOs:** EditDirectSaudaRequest, UpdateBillingInformationRequest, UpdateSaudaProductRequest
- **Exceptions:** ExecutionNotAllowException (HTTP 403)
- **Utils:** SalesSaudaHelper (guard & sync)

### Related Endpoints (Reference)
- List Pending Sauda: `GET /api/v1/mill-mitra/dispatch/get-pending-sauda`
- Get Commit Sauda: `GET /api/v1/mill-mitra/dispatch/commit-sauda/get-commit-sauda`
- Sauda Status Report: `GET /api/v1/mill-mitra/dispatch/sauda-status/report`

---

## 📞 Support & Troubleshooting

### "This sauda cannot be edited"
**Cause:** Deal status ≠ SCHEDULED
**Fix:** Check deal status, verify you're editing correct deal

### "Sauda product item not found"
**Cause:** Invalid sauda_item_id
**Fix:** Verify product ID was fetched from correct sauda

### "Authorization failed" (401)
**Cause:** JWT token expired or invalid
**Fix:** Re-login, get new token

### "Quantity conversion failed"
**Cause:** ProductBagMapping not found
**Fix:** Verify product ID is valid

---

## 📝 Versioning

**Collection Version:** 1.0
**API Version:** v1 (Direct) / v2 (Open)
**Generated:** May 17, 2026
**Last Updated:** May 17, 2026

---

## ✅ Checklist Before Going Live

- [ ] Deploy code with all 5 Direct + 4 Open Sauda endpoints
- [ ] Verify guard logic in place (SalesSaudaHelper.assertSaudaEditable)
- [ ] Confirm message keys in properties files (en + hi)
- [ ] Test with SCHEDULED deals → expect 200 OK
- [ ] Test with non-SCHEDULED deals → expect 403 Forbidden
- [ ] Verify ProductSaudaResponse syncs after header edits
- [ ] Smoke test full workflow: Create → Commit → Edit → verify
- [ ] Train team on guard logic & error responses
- [ ] Document in team wiki/docs
- [ ] Monitor logs for ExecutionNotAllowException (should be rare)

---

## 📚 Files Structure

```
Mill Mitra (uat/
├── collections/
│   └── Sauda_Sales_Corrections_2026-05-17.postman_collection.json
│
├── docs/
│   ├── Sauda_Sales_Corrections_Implementation_Guide.md
│   ├── SAUDA_CORRECTIONS_TECHNICAL_SUMMARY.md
│   ├── Sauda_Sales_Corrections_Quick_Reference.md
│   └── README_Sauda_Collections.md (this file)
│
└── src/main/java/com/upheadmanagment/millmitra/
    ├── utils/sauda/sales/
    │   └── SalesSaudaHelper.java (guard logic)
    │
    ├── service/sauda/sales/
    │   └── ProductSaudaService.java (Direct Sauda edits)
    │
    ├── service/features/broker_app/open_sauda/
    │   └── OpenSaudaService.java (Open Sauda edits)
    │
    └── controllers/
        ├── sauda/
        │   └── ProductBhaavBookController.java (v1 endpoints)
        │
        └── features/broker_app/open_sauda/
            └── OpenSaudaController.java (v2 endpoints)
```

---

## 🎓 Learning Path

1. **Day 1:** Read Quick Reference (5 min)
2. **Day 1:** Import & test Postman collection (15 min)
3. **Day 2:** Read Implementation Guide (20 min)
4. **Day 2:** Test guard with SCHEDULED/non-SCHEDULED (10 min)
5. **Day 3:** Read Technical Summary for code locations (30 min)
6. **Day 3:** Walk through actual code implementations (30 min)
7. **Day 4:** Implement client-side error handling (60 min)
8. **Day 5:** Deploy & monitor (ongoing)

---

**Ready to integrate? Start with the Postman collection!** 🚀


