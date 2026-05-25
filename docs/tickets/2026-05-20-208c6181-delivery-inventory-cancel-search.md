Title: Enhance DeliveryChallan & Inventory services with cancellation and search
Commit: 208c61819d12f3ebb7bdde5b2bc32991c088f299
Author: pr1yansu
Date: 2026-05-20 13:27:38 +0530
Points: 8

Summary:
Enhance DeliveryChallan and Inventory services with cancellation functionality and search capabilities.

Files changed (highlights):
- src/main/java/.../controllers/challan/DeliveryChallanController.java (+15/-2)
- src/main/java/.../service/challan/DeliveryChallanService.java (+91/-7)
- src/main/java/.../service/inventory/InventoryActionService.java (+7/-7)
- src/main/java/.../repository/inventory/InventoryRequestRepo.java (+7/-3)

Acceptance Criteria:
- Cancellation endpoints implemented and validated.
- Search capabilities added for inventory and delivery challans.
- Services updated, tests added as required.

Notes:
Large change touching endpoints and core services; assigned 8 points.

