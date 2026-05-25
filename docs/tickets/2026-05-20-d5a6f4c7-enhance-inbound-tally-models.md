Title: Enhance Inbound and TallyPurchaseVoucher models
Commit: d5a6f4c7f7a31b435a8f43d23336a38a61390a9a
Author: pr1yansu
Date: 2026-05-20 16:40:56 +0530
Points: 8

Summary:
Enhance Inbound and TallyPurchaseVoucher models with additional fields and update queries to filter out deleted records.

Files changed (highlights):
- src/main/java/.../dto/request_response/inward/InboundingDTO.java (+6)
- src/main/java/.../dto/request_response/tally/TallyPurchaseVoucher.java (+7)
- src/main/java/.../entity/inward/InboundDetails.java (+5)
- src/main/java/.../repository/inward/InboundDetailsRepo.java (+12/-4)
- src/main/java/.../service/inward/InboundService.java (+41)
- tests updated: MillMitraApplicationTests (+27/-15)

Acceptance Criteria:
- Models include required fields and queries exclude deleted records.
- Inbound service logic updated and tested.

Notes:
Large change to domain models and services; assigned 8 points.

