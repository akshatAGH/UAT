Title: Enhance InventoryRequest queries and StockManagementService
Commit: c90f54625a67429ab695ce1a7aabcf4386a0a2a3
Author: pr1yansu
Date: 2026-05-20 14:23:56 +0530
Points: 5

Summary:
Enhance InventoryRequest queries and StockManagementService to support conditional search and parent product adjustments.

Files changed:
- src/main/java/.../repository/inventory/InventoryRequestRepo.java (+4/-4)
- src/main/java/.../service/inventory/StockManagementService.java (+27/-1)
- src/main/java/.../service/inventory/WheatStockService.java (+2/-2)

Acceptance Criteria:
- InventoryRequestRepo supports conditional filters for search.
- StockManagementService supports parent product adjustments; results validated.

Notes:
Medium change; assigned 5 points.

