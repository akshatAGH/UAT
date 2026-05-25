Title: Update DeliveryChallan & PurchaseOrderInformationDTO + Database migration
Commit: 1808a20c55398a1bfa8d2e2c7984393622c109f6
Author: pr1yansu
Date: 2026-05-20 18:09:11 +0530
Points: 5

Summary:
Update DeliveryChallan and PurchaseOrderInformationDTO to enhance quantity tracking and add DatabaseMigrationConfig for status column migration.

Files changed:
- src/main/java/.../config/DatabaseMigrationConfig.java (+28)
- src/main/java/.../dto/request_response/sauda/sales/PurchaseOrderInformationDTO.java (+2)
- src/main/java/.../entity/challan/DeliveryChallan.java (+1/-1)

Acceptance Criteria:
- Quantity tracking improvements present and validated.
- Database migration config added and sample migration verified in local profile.

Notes:
Medium change; assigned 5 points.

