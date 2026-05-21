Title: Add form9RDate and form5RDate to InboundDetails
Commit: e04fcd84713f7e597aa00875cd36597dd84bd91c
Author: pr1yansu
Date: 2026-05-20 20:10:07 +0530
Points: 3

Summary:
Add form9RDate and form5RDate fields to InboundDetails and related classes for enhanced date tracking.

Files changed:
- src/main/java/.../dto/request_response/inward/InboundingDTO.java (+5)
- src/main/java/.../dto/request_response/inward/record/InboundUpdateRequest.java (+4/-1)
- src/main/java/.../entity/inward/InboundDetails.java (+2)
- src/main/java/.../service/inward/InboundService.java (+2)
- src/main/java/.../service/inward/receipt/ReceiptGenerated.java (+10/-5)

Acceptance Criteria:
- New date fields present in DTOs and entity and persisted correctly.
- Services and receipt generation include these fields where applicable.
- Backward compatibility: API consumers without these fields still work (nullable handling).

Notes:
Small to medium change; assigned 3 points.

