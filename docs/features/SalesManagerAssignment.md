# Sales Manager Assignment Feature

## Overview

This feature enables the assignment of sales managers to Distributors and Traders in the Mill Mitra system. It
implements a many-to-many relationship between sales managers (Users) and customers (Distributors/Traders).

## Implementation Date

January 20, 2026

## Database Schema

### New Table: `customer_sales_manager`

This table maintains the many-to-many relationship between customers and sales managers.

**Columns:**

- `id` (BIGINT, PRIMARY KEY, AUTO_INCREMENT)
- `customer_id` (BIGINT, NOT NULL) - References the Customer table
- `sales_manager_id` (BIGINT, NOT NULL) - References the User table
- `created_at` (TIMESTAMP)
- `updated_at` (TIMESTAMP)
- `deleted` (BOOLEAN, DEFAULT FALSE)
- `created_by` (BIGINT)
- `updated_by` (BIGINT)

## Components Created/Modified

### 1. New Entity

**File:** `CustomerSalesManager.java`

- Location: `com.upheadmanagment.millmitra.entity.contactmanagement`
- Purpose: JPA entity representing the many-to-many mapping
- Key Fields:
    - `customerId`: ID of the distributor/trader
    - `salesManagerId`: ID of the sales manager (User)

### 2. New Repository

**File:** `CustomerSalesManagerRepo.java`

- Location: `com.upheadmanagment.millmitra.repository.contactmanagement`
- Purpose: Data access layer for sales manager assignments
- Key Methods:
    - `findAllByCustomerIdAndDeletedFalse(Long customerId)`
    - `findAllBySalesManagerIdAndDeletedFalse(Long salesManagerId)`
    - `findAllByCustomerIdInAndDeletedFalse(Collection<Long> customerIds)`
    - `findByCustomerIdAndSalesManagerIdAndDeletedFalse(Long customerId, Long salesManagerId)`
    - `existsByCustomerIdAndSalesManagerIdAndDeletedFalse(Long customerId, Long salesManagerId)`

### 3. Updated DTO

**File:** `CustomerDto.java`

- Added Fields:
    - `salesManagerIds` (List<Long>) - Write-only, for assignment operations
    - `salesManagers` (List<UserDTO>) - Read-only, populated in responses

### 4. Updated Base Service

**File:** `BaseService.java`

- Modified Method: `mapFromCustomerEntityForSales(Customer customer)`
- Enhancement: Automatically loads and populates sales managers list for distributors and traders

### 5. Updated Services

#### DistributorService.java

New Methods:

- `assignSalesManager(Long distributorId, Long salesManagerId)` - Assigns a single sales manager
- `assignMultipleSalesManagers(Long distributorId, List<Long> salesManagerIds)` - Assigns multiple sales managers
- `unassignSalesManager(Long distributorId, Long salesManagerId)` - Removes a sales manager assignment
- `updateSalesManagers(Long distributorId, List<Long> salesManagerIds)` - Replaces all sales manager assignments

#### TraderService.java

New Methods:

- `assignSalesManager(Long traderId, Long salesManagerId)` - Assigns a single sales manager
- `assignMultipleSalesManagers(Long traderId, List<Long> salesManagerIds)` - Assigns multiple sales managers
- `unassignSalesManager(Long traderId, Long salesManagerId)` - Removes a sales manager assignment
- `updateSalesManagers(Long traderId, List<Long> salesManagerIds)` - Replaces all sales manager assignments

### 6. Updated Controllers

#### DistributorController.java

New Endpoints:

- `POST /api/features/distributors/{distributorId}/sales-manager/{salesManagerId}` - Assign single sales manager
- `POST /api/features/distributors/{distributorId}/sales-managers` - Assign multiple sales managers
- `DELETE /api/features/distributors/{distributorId}/sales-manager/{salesManagerId}` - Unassign sales manager
- `PUT /api/features/distributors/{distributorId}/sales-managers` - Update all sales managers

#### TraderController.java

New Endpoints:

- `POST /api/features/traders/{traderId}/sales-manager/{salesManagerId}` - Assign single sales manager
- `POST /api/features/traders/{traderId}/sales-managers` - Assign multiple sales managers
- `DELETE /api/features/traders/{traderId}/sales-manager/{salesManagerId}` - Unassign sales manager
- `PUT /api/features/traders/{traderId}/sales-managers` - Update all sales managers

## API Usage Examples

### 1. Assign a Single Sales Manager to Distributor

```http
POST /api/features/distributors/123/sales-manager/456
```

**Response:**

```json
{
  "status": 200,
  "message": "Success",
  "data": {
    "id": 123,
    "name": "ABC Distributors",
    "salesManagers": [
      {
        "id": 456,
        "firstName": "John",
        "lastName": "Doe",
        "email": "john.doe@example.com"
      }
    ]
  }
}
```

### 2. Assign Multiple Sales Managers to Trader

```http
POST /api/features/traders/789/sales-managers
Content-Type: application/json

[456, 457, 458]
```

### 3. Update All Sales Managers for Distributor

```http
PUT /api/features/distributors/123/sales-managers
Content-Type: application/json

[460, 461]
```

**Note:** This replaces all existing assignments with the new list.

### 4. Unassign a Sales Manager from Trader

```http
DELETE /api/features/traders/789/sales-manager/456
```

### 5. Get Distributor with Sales Managers

```http
GET /api/features/distributors/get?page=0&size=10
```

**Response includes sales managers:**

```json
{
  "status": 200,
  "message": "Success",
  "data": {
    "content": [
      {
        "id": 123,
        "name": "ABC Distributors",
        "distributor": true,
        "salesManagers": [
          {
            "id": 456,
            "firstName": "John",
            "lastName": "Doe"
          },
          {
            "id": 457,
            "firstName": "Jane",
            "lastName": "Smith"
          }
        ]
      }
    ],
    "pagination": {
      "page": 0,
      "totalElements": 1,
      "totalPages": 1
    }
  }
}
```

## Business Logic

### Validation Rules

1. **Distributor/Trader Check:** Customer must be marked as a distributor or trader
2. **Sales Manager Existence:** Sales manager (User) must exist in the system
3. **Duplicate Prevention:** System prevents duplicate assignments
4. **Soft Delete:** Assignments use soft delete (deleted flag) for audit trail

### Assignment Behavior

- **Single Assignment:** Adds one sales manager if not already assigned
- **Multiple Assignment:** Adds multiple sales managers, skipping duplicates
- **Update:** Soft-deletes all existing assignments and creates new ones
- **Unassign:** Soft-deletes the specific assignment

### Data Retrieval

- Sales managers are automatically loaded when fetching distributor/trader details
- Only active (non-deleted) sales manager assignments are returned
- Sales managers list is null if no assignments exist

## Database Migration Required

Execute the following SQL to create the new table:

```sql
CREATE TABLE customer_sales_manager
(
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id      BIGINT NOT NULL,
    sales_manager_id BIGINT NOT NULL,
    created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted          BOOLEAN   DEFAULT FALSE,
    created_by       BIGINT,
    updated_by       BIGINT,
    FOREIGN KEY (customer_id) REFERENCES customer (id),
    FOREIGN KEY (sales_manager_id) REFERENCES users (id),
    INDEX idx_customer_id (customer_id),
    INDEX idx_sales_manager_id (sales_manager_id),
    INDEX idx_deleted (deleted)
);
```

## Testing Checklist

- [ ] Create distributor and assign single sales manager
- [ ] Create trader and assign multiple sales managers
- [ ] Update sales manager list for existing distributor
- [ ] Unassign specific sales manager from trader
- [ ] Verify sales managers appear in GET distributor/trader responses
- [ ] Test validation: assign to non-distributor customer
- [ ] Test validation: assign non-existent sales manager
- [ ] Test duplicate assignment prevention
- [ ] Verify soft delete behavior
- [ ] Test pagination with sales managers loaded

## Notes

- The feature uses **soft delete** pattern consistent with the rest of the application
- Sales manager assignments are **lazily loaded** only for distributors and traders
- The implementation follows the existing **BrokerApp** architectural patterns
- All methods are **transactional** to ensure data consistency
- **@SneakyThrows** is used to handle checked exceptions following project conventions

## Future Enhancements

1. Add sales manager assignment history tracking
2. Implement sales manager-specific reporting
3. Add notification system for assignment changes
4. Create dashboard for sales managers to view their assigned distributors/traders
5. Add bulk assignment/unassignment operations
