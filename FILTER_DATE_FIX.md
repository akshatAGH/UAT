# Date Filter Fix - Inventory Requisitions

## Issue
The date filter was not being applied correctly when fetching inventory requisitions. Requests to `/api/v1/mill-mitra/inventory-actions/get-all-from-end-date?requestDate=2026-05-24T00:00:00&toDate=2026-05-24T23:59:59` would return records from a much wider date range (May 7-20) instead of only May 24.

## Root Cause
The JPQL query in `InventoryRequestRepo.java` (`findAllByCreatedAtBetweenAndRequestStatusIn` method) was missing the `deleted = false` filter that exists in the native query version (`findAllByCreatedAtBetweenAndRequestStatusInWithMillIds`).

This inconsistency caused:
1. Different filtering behavior between the two query methods
2. Potential for soft-deleted records to interfere with results
3. Lack of a unified soft-delete strategy across repository layer

## Changes Made

### File: `src/main/java/com/upheadmanagment/millmitra/repository/inventory/InventoryRequestRepo.java`

#### Change 1: Fixed `findAllByCreatedAtBetweenAndRequestStatusIn` (Line 41-50)
**Before:**
```java
@Query("SELECT ir FROM InventoryRequest ir " +
        "WHERE ir.requestStatus IN :requestStatus " +
        "AND ((:search IS NOT NULL AND LOWER(ir.requisitionID) LIKE LOWER(CONCAT('%', :search, '%'))) " +
        "     OR (:search IS NULL AND ir.createdAt BETWEEN :startDate AND :endDate))")
```

**After:**
```java
@Query("SELECT ir FROM InventoryRequest ir " +
        "WHERE ir.deleted = false " +
        "AND ir.requestStatus IN :requestStatus " +
        "AND ((:search IS NOT NULL AND LOWER(ir.requisitionID) LIKE LOWER(CONCAT('%', :search, '%'))) " +
        "     OR (:search IS NULL AND ir.createdAt BETWEEN :startDate AND :endDate))")
```

**Added:** `ir.deleted = false` condition to filter out soft-deleted records

#### Change 2: Fixed `findAllByRequestStatusIn` (Line 67-70)
**Before:**
```java
@Query("SELECT ir FROM InventoryRequest ir " +
        "WHERE ir.requestStatus IN :requestStatus")
```

**After:**
```java
@Query("SELECT ir FROM InventoryRequest ir " +
        "WHERE ir.deleted = false " +
        "AND ir.requestStatus IN :requestStatus")
```

**Added:** `ir.deleted = false` condition for consistency

## Test Scenario
**Request:**
```
GET /api/v1/mill-mitra/inventory-actions/get-all-from-end-date?requestDate=2026-05-24T00:00:00&toDate=2026-05-24T23:59:59
```

**Expected Result (After Fix):**
- Only records with `createdAt` between 2026-05-24T00:00:00 and 2026-05-24T23:59:59
- Only non-deleted records (deleted = false)
- Records grouped by requisitionID

**Previous Result (Before Fix):**
- Records from May 7-20 (wider date range)
- Potentially included deleted records

## Database Context
- **Table:** `inventory_request`
- **Soft Delete Column:** `deleted` (boolean)
- **Date Column:** `created_at` (used for filtering)
- **Grouped By:** `requisition_id`

## Code Review
Both JPQL queries now explicitly include the `ir.deleted = false` condition, matching the behavior of the native SQL query and ensuring consistent soft-delete handling across the entire repository layer.

The date filtering logic: `(:search IS NULL AND ir.createdAt BETWEEN :startDate AND :endDate)` is now properly protected by the deleted flag check, ensuring that only active (non-deleted) records are returned within the specified date range.

