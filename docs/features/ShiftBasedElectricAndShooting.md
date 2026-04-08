# Shift-Based Electric and Shooting Reports

## Feature Flags
Enable both flags in the active `feature_{profile}.properties` file:

- `feature.shooting.shiftwise.enabled`
- `feature.electricity.shiftwise.enabled`

When these are `true`, the system supports shift-wise selection for report generation and data entry mapping.

## Shift Timing Configuration
Shift windows are configured in `ShiftProperties` and mapped to runtime shift logs in `ShiftIdLog`.

Examples:
- Morning: 06:00-14:00
- Evening: 14:00-22:00
- Night: 22:00-06:00

All transactions are mapped by `shiftId` created from these configured windows.

## Data Entry Guidance
For shooting/electric entry (`POST /api/v1/mill-mitra/shooting-report/create`):

1. Select or pass `shiftId` from the active shift list (when shiftwise feature is enabled).
2. If `shiftId` is not provided, backend falls back to current time based mapping.
3. Each shift should have its own separate entry to avoid cross-shift mixing.

## Report Generation Guidance
Use:
- `GET /api/v1/mill-mitra/shooting-report/get-shooting-report?...&shiftId={shiftId}`
- `GET /api/v1/mill-mitra/dashboard/purchase/get-purchase-dashboard?...&shiftId={shiftId}`

Behavior:
- If `shiftId` is provided and features are enabled, report is filtered to that shift only.
- Without `shiftId`, report uses the date range/day aggregation behavior.

## Interpreting Shift Data
- Compare values shift-to-shift, not only day totals.
- High electricity in one shift with low production indicates shift-level inefficiency.
- Validate missing shift entries before interpreting daily trends.

