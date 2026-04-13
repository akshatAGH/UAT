# Shooting and Electric Shift-wise Reporting

## Scope
This feature enables shift-based filtering for the Electric + Shooting report data (same report payload), for:
- API: `GET /api/v1/mill-mitra/shooting-report/get-shooting-report`
- CSV: `GET /api/v1/mill-mitra/csv-reports/shooting`

## Feature Flags
Configure through `feature*.properties`:
- `feature.shooting.shift_wise_report.enabled`
- `feature.shooting.shift_selection.enabled`

Behavior:
- If `shift_wise_report` is `false`: report works as before (no shift filtering).
- If `shift_wise_report` is `true` and `shift_selection` is `false`: data is shift-tagged, but request-based shift filter is ignored.
- If both are `true`: users can filter by `shiftId` and/or `shift`.

## Request Examples
### API report by shift id
`GET /api/v1/mill-mitra/shooting-report/get-shooting-report?fromDate=2026-04-10T00:00:00&toDate=2026-04-10T23:59:59&shiftId=SHIFT-20260410-1`

### API report by shift enum
`GET /api/v1/mill-mitra/shooting-report/get-shooting-report?fromDate=2026-04-10T00:00:00&toDate=2026-04-10T23:59:59&shift=DAY_SHIFT`

### CSV by shift
`GET /api/v1/mill-mitra/csv-reports/shooting?startDate=2026-04-10T00:00:00&endDate=2026-04-10T23:59:59&shift=NIGHT_SHIFT`

## Data Entry Guidance
- During shooting entry, `shiftId` should be the active shift log id.
- If `feature.shooting.shift_selection.enabled=true`, UI may pass explicit `shiftId`.
- If not passed, backend uses current shift derived from configured shift windows.

## Interpretation Guidance
- Use `shiftId` when exact operational shift instance is needed.
- Use `shift` (`DAY_SHIFT`/`NIGHT_SHIFT`) for high-level daily analysis.
- Electric totals in report are still computed from shooting components (`wholeMeal`, `cleaning`, `light`, plus mill units), but now can be viewed per shift.

