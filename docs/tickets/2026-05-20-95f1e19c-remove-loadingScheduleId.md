Title: Remove loadingScheduleId from DeliveryChallan
Commit: 95f1e19ccd053528555f4db44c10048b86992005
Author: pr1yansu
Date: 2026-05-20 19:44:49 +0530
Points: 3

Summary:
Remove loadingScheduleId from DeliveryChallan and related classes to simplify data handling.

Files changed:
- src/main/java/.../dto/request_response/challan/DeliveryChallanDTO.java (0/-1)
- src/main/java/.../entity/challan/DeliveryChallan.java (0/-3)
- src/main/java/.../service/BaseService.java (0/-1)
- src/main/java/.../service/challan/DeliveryChallanService.java (0/-17)

Acceptance Criteria:
- loadingScheduleId removed from DTOs/entities and not used in services.
- Existing consumers updated or migrations planned where needed.
- Database and migration plan reviewed (if column still exists, mark deprecated vs remove).

Notes:
Medium change touching domain model and service logic. Assigned 3 points.

