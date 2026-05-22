Title: Enhance DeliveryChallan/DispatchDelivery repos & PurchaseService calculations
Commit: 50084cfdba084172887afb2822702f14a124207f
Author: pr1yansu
Date: 2026-05-20 17:02:36 +0530
Points: 8

Summary:
Enhance DeliveryChallan and DispatchDelivery repositories with new methods for fetching non-deleted records and update PurchaseService to calculate dispatched quantities.

Files changed (highlights):
- src/main/java/.../service/BaseService.java (+95/-3)
- src/main/java/.../service/dashboard/PurchaseService.java (+166/-59)
- src/main/java/.../service/tally/TallyService.java (+24/-6)
- repository changes for DeliveryChallanRepo, DeliveryLogRepo, DispatchProductsRecordRepo

Acceptance Criteria:
- Repos provide non-deleted record queries and are used by services.
- PurchaseService calculates dispatched quantities correctly; relevant reports and endpoints updated.
- Tests and migration notes included as needed.

Notes:
Large-impact change across services and repos. Assigned 8 points.

