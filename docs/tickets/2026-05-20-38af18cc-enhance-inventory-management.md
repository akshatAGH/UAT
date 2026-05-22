Title: Enhance inventory management
Commit: 38af18cc709af7aa93a2a03e8ea05fa27ac6e028
Author: pr1yansu
Date: 2026-05-20 20:16:45 +0530
Points: 8

Summary:
Enhance inventory management: add new DTOs for stock reporting, update existing entities for better data handling, and improve query methods for delivery logs and sauda products.

Top changed files (from commit numstat):
- collections/Sauda_Sales_Corrections_2026-05-17.postman_collection.json (+583)
- docs/BULK_PRODUCT_EDITING_FEATURE.md (+441)
- docs/BULK_PRODUCT_EDITING_QUICK_START.md (+174)
- docs/README_Sauda_Collections.md (+461)
- docs/SAUDA_CORRECTIONS_TECHNICAL_SUMMARY.md (+494)
- src/main/java/.../config/DatabaseMigrationConfig.java (+28)
- src/main/java/.../controllers/challan/DeliveryChallanController.java (+35/-5)
- src/main/java/.../controllers/features/broker_app/open_sauda/OpenSaudaController.java (+96/-4)
- src/main/java/.../dto/features/broker_app/request/open_sauda/EditOpenSaudaRequest.java (+98)

Description / Acceptance Criteria:
- New DTOs for stock reporting added and wired to relevant endpoints.
- Entities updated to support improved data handling (associated mills, JSON fields, converters if needed).
- Query methods for delivery logs and sauda products return expected filtered results and exclude deleted records.
- Sanity checks: relevant unit/integration tests updated or provided; manual smoke test on Inventory and Open Sauda flows.

Notes:
This is a large change touching documentation, collections and multiple controllers/DTOs. Assigned 8 points (large work / multiple areas). Link to commit for review: `git show 38af18cc709af7aa93a2a03e8ea05fa27ac6e028`.

