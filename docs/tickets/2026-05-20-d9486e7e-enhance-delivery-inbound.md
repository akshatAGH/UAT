Title: Enhance delivery and inbound processing
Commit: d9486e7e1649d2b1cc7b472b7b9a10eb0b331c30
Author: pr1yansu
Date: 2026-05-20 19:18:02 +0530
Points: 8

Summary:
Add new fields and methods to enhance delivery and inbound processing, update repos and controllers to handle the changes and filter deleted records.

Top files changed (partial):
- src/main/java/.../config/DatabaseMigrationConfig.java (+28)
- src/main/java/.../controllers/challan/DeliveryChallanController.java (+16/-3)
- src/main/java/.../controllers/inventory/InventoryActionController.java (+3/-2)
- src/main/java/.../dto/request_response/challan/DeliveryChallanDTO.java (+5)
- src/main/java/.../dto/request_response/inward/InboundingDTO.java (+6)
- src/main/java/.../repository/challan/DeliveryChallanRepo.java (+6/-2)
- src/main/java/.../repository/dispatch/DispatchProductsRecordRepo.java (+2)

Acceptance Criteria:
- New fields are available and used appropriately in services/controllers.
- Repositories return non-deleted records where required.
- Delivery and Inbound flows validated against expected scenarios.

Notes:
Large scope across controllers, DTOs, repositories; assigned 8 points.

