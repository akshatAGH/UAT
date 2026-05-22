Title: Add duplicate ID check in SalesSaudaHelper
Commit: 10b3c5f854984804b4bb8171881bfa0ab1f33421
Author: pr1yansu
Date: 2026-05-20 19:10:27 +0530
Points: 3

Summary:
Add duplicate ID check in SalesSaudaHelper to prevent accidental overwrites of product updates.

Files changed:
- src/main/java/.../utils/sauda/sales/SalesSaudaHelper.java (+8/-10)

Acceptance Criteria:
- Helper detects duplicate product line IDs and throws or logs appropriate error.
- No regression in Sauda product update flows; tests added/updated.

Notes:
Small to medium fix; assigned 3 points.

