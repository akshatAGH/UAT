# Sauda Sales Corrections Implementation Guide

## Overview

This document outlines the comprehensive changes made to the Mill Mitra Sales Sauda module to support controlled corrections after deal creation. The implementation introduces a central guard mechanism that ensures only SCHEDULED saudas (deals) can be edited, preventing unintended modifications to dispatched or expired deals.

**Date:** May 17, 2026
**Version:** 1.0
**Applies to:** Direct Sauda v1 `/api/v1/mill-mitra/dispatch` and Open Sauda v2 `/api/v2/mill-mitra/features/open-sauda`

---

## Key Components

### 1. Central Guard: `SalesSaudaHelper.assertSaudaEditable()`

**Location:** `com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper` (lines 398-410)

**Purpose:** Ensures the sauda is still editable (status = SCHEDULED). Corrections are blocked once the deal is fully dispatched.

**Validation Logic:**
```java
public void assertSaudaEditable(PurchaseOrderInformation poi) throws ExecutionNotAllowException {
    if (poi == null || poi.getProductSaudaResponseId() == null) {
        return;
    }
    ProductSaudaResponse psr = productSaudaResponseRepo.findById(poi.getProductSaudaResponseId()).orElse(null);
    if (psr == null) {
        return;
    }
    if (!ProductResponse.SCHEDULED.equals(psr.getOfficerStatus())) {
        throw new ExecutionNotAllowException(
            massagesUtil.languageProcess("SalesSaudaHelper.sauda.edit.notAllowed.message", null)
        );
    }
}
```

**Stateful Behavior:**
- **SCHEDULED:** ✅ Editable - Minor fixes allowed
- **DISPATCHED:** ❌ Locked - Corrections blocked
- **Other Status:** ❌ Locked - Corrections blocked

**Error Response (403):**
```json
{
  "status": 403,
  "message": "This sauda cannot be edited. Only SCHEDULED deals accept corrections.",
  "data": null
}
```

### 2. Synchronization: `syncProductSaudaResponseHeader()`

**Location:** `com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper` (lines 424-437)

**Purpose:** Keeps `ProductSaudaResponse` party and logistics fields aligned with the edited sauda book header.

**Synchronized Fields:**
- `brokerId`
- `customerId`
- `regionId`
- `deliveryType`
- `expectedDeliveryDate`

**Trigger:** Called automatically after successful header edit in:
- `ProductSaudaService.editDirectSauda()`
- `OpenSaudaService.editOpenSauda()`

---

## Direct Sauda Endpoints (v1)

### Base Path
```
/api/v1/mill-mitra/dispatch/purchase-order
```

### 1. Edit Header (Full Correction)

**Endpoint:** `PUT /{id}/edit`

**Purpose:** Full header-level edit of a Direct Sales Sauda.
Updates party details, logistical fields, PO identification and billing amounts in a single request.

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:**
```json
{
  "brokerId": 1,
  "customerId": 2,
  "contactName": "John Doe",
  "mobileNumber": "+919876543210",
  "supplierName": "Supplier Inc",
  "stateId": 1,
  "regionId": 5,
  "address": "123 Main Street",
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
  "totalAmount": 61000.00
}
```

**Special Rules:**
- `brokerId` / `customerId` ≤ 0 → set to `null`
- `expectedDeliveryDate` / `saudaExpiry` normalized to end-of-day (23:59:59)
- `discountUnit` skipped when blank
- Only non-null fields applied (partial-update semantics)

**Post-Edit:** `syncProductSaudaResponseHeader()` called to sync party/logistics

---

### 2. Edit Billing (Billing-Only Correction)

**Endpoint:** `PUT /{id}/billing-edit`

**Purpose:** Updates only billing-related fields. All other sauda data remains untouched.

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:**
```json
{
  "billingAmount": 52000.00,
  "freightAmount": 5500.00,
  "additionalAmount": 1200.00,
  "discount": 500.00,
  "discountUnit": "Percentage",
  "gst": 5400.00,
  "totalAmount": 64200.00
}
```

**Fields Supported:**
- `billingAmount`
- `freightAmount`
- `additionalAmount`
- `discount`
- `discountUnit` (skipped if blank)
- `GST`
- `totalAmount`

**Behavior:** Partial updates - `null` values keep existing database values

---

### 3. Add Product Line

**Endpoint:** `POST /{id}/products/add`

**Purpose:** Appends a new product line to an existing Direct Sales Sauda.

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:**
```json
{
  "id": 15,
  "outsourceMainProductId": null,
  "quantityPerBag": 100,
  "quantityPerUnit": null,
  "productUnitPrice": 2500.00,
  "freightAmount": 250.00,
  "additionalAmount": 50.00
}
```

**Auto-Calculation:**
- If `quantityPerBag` provided: `quantityPerUnit` (quintals) auto-calculated via bag-weight ratio
- If `quantityPerUnit` provided: `quantityPerBag` auto-calculated
- EX_MILL delivery: freight automatically set to 0

**Default Pricing:**
- `unitPricePerQuintal`: Fetched from `ExMillPrice` if not provided
- `freightAmount`: Resolved from freight table if not provided

---

### 4. Edit Product Line

**Endpoint:** `PUT /{id}/products/{saudaItemId}/edit`

**Purpose:** Corrects a specific product line (quantity, prices, freight).

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:**
```json
{
  "productId": 15,
  "outsourceMainProductId": null,
  "quantityPerBag": 120,
  "quantityPerUnit": null,
  "unitPricePerQuintal": 2600.00,
  "freightAmount": 300.00,
  "additionalAmount": 60.00
}
```

**Features:**
- Product can be switched (ProductBagMapping can change)
- Quantity and price auto-conversion like add endpoint
- Partial updates - omitted fields keep existing values

---

### 5. Remove Product Line

**Endpoint:** `PUT /{id}/products/{saudaItemId}/remove`

**Purpose:** Soft-deletes a product line (sets `deleted = true`).

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:** (empty)

**Note:** Hard deletes are never performed; soft delete ensures audit trail is preserved.

---

## Open Sauda Endpoints (v2)

### Base Path
```
/api/v2/mill-mitra/features/open-sauda
```

All Open Sauda endpoints mirror their Direct Sauda counterparts with the same guard logic.

### 1. Edit Header

**Endpoint:** `PUT /{id}/edit`

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:**
```json
{
  "brokerId": 2,
  "customerId": 3,
  "contactName": "Jane Smith",
  "mobileNumber": "+919876543211",
  "supplierName": "Open Supplier Ltd",
  "stateId": 2,
  "regionId": 6,
  "address": "456 Oak Avenue",
  "deliveryType": "EX_MILL",
  "purchaseOrderNumber": "OSP-2605-001",
  "purchaseOrderDate": "2026-05-17T10:00:00",
  "expectedDeliveryDate": "2026-05-25T00:00:00",
  "saudaExpiry": "2026-06-20T00:00:00",
  "totalQuantity": 500.00,
  "billingAmount": 100000.00,
  "freightAmount": 0.00,
  "additionalAmount": 2000.00,
  "discount": 0.00,
  "discountUnit": "Percentage",
  "gst": 10000.00,
  "totalAmount": 112000.00
}
```

**Additional Field:** `totalQuantity` - The ceiling/limit for open-sauda deliveries

---

### 2. Add Product Line

**Endpoint:** `POST /{id}/products/add`

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:** (same as Direct Sauda)

---

### 3. Edit Product Line

**Endpoint:** `PUT /{id}/products/{saudaItemId}/edit`

**Guards Applied:** `assertSaudaEditable()` ✓

**Request Body:** (same as Direct Sauda)

---

### 4. Remove Product Line

**Endpoint:** `PUT /{id}/products/{saudaItemId}/remove`

**Guards Applied:** `assertSaudaEditable()` ✓

---

## Delivery Challan Impact

The same guard is applied when updating or removing challan items:

**Affected Operations:**
- `updateChallanItem(challanId, itemId, request)`
- `removeChallanItem(challanId, itemId)`

**Guard Implementation:**
Uses the linked sauda ID to fetch the PurchaseOrderInformation and applies `assertSaudaEditable()`

**Behavior:**
- If the parent sauda is not SCHEDULED → 403 Forbidden
- If the parent sauda is SCHEDULED → operation proceeds

---

## Message Keys & Internationalization

### Error Message (Guard Failure)

**Key:** `SalesSaudaHelper.sauda.edit.notAllowed.message`

**English (`messages.properties`):**
```
SalesSaudaHelper.sauda.edit.notAllowed.message=This sauda cannot be edited. Only SCHEDULED deals accept corrections.
```

**Hindi (`messages_hi.properties`):**
```
SalesSaudaHelper.sauda.edit.notAllowed.message=यह साउदा संपादित नहीं किया जा सकता। केवल योजनाबद्ध सौदे सुधार स्वीकार करते हैं।
```

**Usage:** Language controlled via `Process_language` header (en/hi)

---

## Workflow: Typical Use Case

### Scenario: Broker Provides Updated Quantities/Prices After Deal Committed

1. **Deal Created & Committed**
   - Status: SCHEDULED
   - Party: Broker A
   - Product: Wheat 50kg bags, Qty: 100, Price: ₹2500/bag

2. **Broker Requests Small Correction**
   - New Qty: 120 bags
   - New Price: ₹2600/bag

3. **API Call: Edit Product Line**
   ```
   PUT /api/v1/mill-mitra/dispatch/purchase-order/1001/products/101/edit
   {
     "quantityPerBag": 120,
     "unitPricePerQuintal": 2600.00
   }
   ```

4. **Guard Check:**
   - Fetches PurchaseOrderInformation(1001)
   - Resolves ProductSaudaResponse via `productSaudaResponseId`
   - Checks status: SCHEDULED ✓
   - Proceeds with update

5. **Post-Update:** ProductSaudaResponse automatically synced with new party/logistics if header was edited

6. **Result:** 200 OK with updated PurchaseOrderInformationDTO

### Failure Scenario: Attempt to Edit Dispatched Deal

1. **Deal Status:** DISPATCHED
2. **API Call:** Same as above
3. **Guard Check:**
   - Fetches PurchaseOrderInformation
   - Resolves ProductSaudaResponse
   - Checks status: DISPATCHED ✗
   - Throws ExecutionNotAllowException

4. **Response:**
   ```json
   {
     "status": 403,
     "message": "This sauda cannot be edited. Only SCHEDULED deals accept corrections.",
     "data": null
   }
   ```

---

## Implementation Strategy for Clients

### Web/Mobile App Flow

1. **Fetch Pending Saudas**
   ```
   GET /api/v1/mill-mitra/dispatch/get-pending-sauda?requestDate=2026-05-17
   ```
   - Displays saudas with SCHEDULED status
   - Users can click "Edit" for any SCHEDULED deal

2. **Show Edit Form**
   - Pre-populate fields from PurchaseOrderInformationDTO
   - Highlight correctable fields (party, logistics, billing, products)

3. **Submit Correction**
   - POST/PUT to appropriate endpoint
   - Handle 403 with grace: "This deal can no longer be edited"
   - Refresh list to reflect updated deal

4. **Dynamic Form Behavior**
   - Only enable edit buttons for SCHEDULED saudas
   - Disable edit if status changes to DISPATCHED during viewing

---

## Error Handling

### REST Exception Handler Mapping

**Exception:** `ExecutionNotAllowException`
**HTTP Status:** 403 Forbidden
**Response Format:**
```json
{
  "status": 403,
  "message": "<localized message>",
  "data": null
}
```

### How to Handle in Client Code

```javascript
// JavaScript / Fetch
try {
  const response = await fetch(`${baseUrl}/api/v1/mill-mitra/dispatch/purchase-order/${id}/edit`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
      'Process_language': 'en'
    },
    body: JSON.stringify(updateData)
  });

  if (!response.ok) {
    if (response.status === 403) {
      alert('This deal is no longer editable. Only SCHEDULED deals accept corrections.');
      return;
    }
    throw new Error(`HTTP ${response.status}`);
  }

  const result = await response.json();
  // Update UI with result.data
} catch (err) {
  console.error('Edit failed:', err);
}
```

---

## Testing Checklist

- [ ] Create Direct Sauda and verify SCHEDULED status
- [ ] Edit Direct Sauda header → 200 OK
- [ ] Edit Direct Sauda billing → 200 OK
- [ ] Add product line to Direct Sauda → 200 OK
- [ ] Edit product line → 200 OK
- [ ] Remove product line → 200 OK
- [ ] Change deal status to DISPATCHED
- [ ] Attempt edit → 403 Forbidden (expected)
- [ ] Create Open Sauda and repeat tests
- [ ] Verify ProductSaudaResponse synced after header edit
- [ ] Test with both EN and HI language headers
- [ ] Verify soft deletes (deleted=true, not removed from DB)

---

## Postman Collection

A complete Postman collection is available:
**File:** `Sauda_Sales_Corrections_2026-05-17.postman_collection.json`

**Setup:**
1. Import collection into Postman
2. Create environment with variables:
   - `base_url`: http://localhost:8080
   - `jwt_token`: (from login endpoint)
   - `purchase_order_id`: (from list endpoint)
   - `sauda_item_id`: (from get endpoint)
3. Run requests with proper headers

---

## Summary

| Operation | Endpoint | Method | Guard | Sync |
|-----------|----------|--------|-------|------|
| Direct Sauda - Edit Header | /{id}/edit | PUT | ✓ | ✓ |
| Direct Sauda - Edit Billing | /{id}/billing-edit | PUT | ✓ | ✗ |
| Direct Sauda - Add Product | /{id}/products/add | POST | ✓ | ✗ |
| Direct Sauda - Edit Product | /{id}/products/{itemId}/edit | PUT | ✓ | ✗ |
| Direct Sauda - Remove Product | /{id}/products/{itemId}/remove | PUT | ✓ | ✗ |
| Open Sauda - Edit Header | /{id}/edit | PUT | ✓ | ✓ |
| Open Sauda - Add Product | /{id}/products/add | POST | ✓ | ✗ |
| Open Sauda - Edit Product | /{id}/products/{itemId}/edit | PUT | ✓ | ✗ |
| Open Sauda - Remove Product | /{id}/products/{itemId}/remove | PUT | ✓ | ✗ |

**Legend:**
- ✓ = Guard applied / Sync performed
- ✗ = Guard not needed / Sync not applicable

---

**Generated:** May 17, 2026
**Last Updated:** May 17, 2026


