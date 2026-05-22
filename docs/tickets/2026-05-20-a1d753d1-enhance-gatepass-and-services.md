Title: Enhance GatePassRepo + handle null bag weights
Commit: a1d753d19117fb03b9e303f35ba17189c9003552
Author: pr1yansu
Date: 2026-05-20 17:44:06 +0530
Points: 3

Summary:
Enhance GatePassRepo with new method for fetching truck info and update PurchaseService and SalesDashboardService to handle null bag weights.

Files changed:
- src/main/java/.../repository/inward/GatePassRepo.java (+17)
- src/main/java/.../service/dashboard/PurchaseService.java (+2/-2)
- src/main/java/.../service/dashboard/SalesDashboardService.java (+6/-6)

Acceptance Criteria:
- New repo method available and covered by unit tests.
- Services handle null bag weights without NPE; calculations adjusted.

Notes:
Medium task; assigned 3 points.

