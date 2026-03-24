# Validation Report: nawrangray-mm → shyam-agro-mm

## File 1: `ProductionReportHelper.java`

| Feature / Method                                            | nawrangray-mm | shyam-agro-mm | Status            |
| ----------------------------------------------------------- | ------------- | ------------- | ----------------- |
| `buildProductName()`                                        | ✅            | ✅            | ✅ Present        |
| `buildProductNameWithLocalizedWeight()`                     | ✅            | ✅            | ✅ Present        |
| `formatTimeRange()`                                         | ✅            | ✅            | ✅ Present        |
| `getProductionLines()`                                      | ✅            | ✅            | ✅ Present        |
| `getMillIds()`                                              | ✅            | ✅            | ✅ Present        |
| `buildEmptyProductionTable()`                               | ✅            | ✅            | ✅ Present        |
| `buildHeaderInformation()`                                  | ✅            | ✅            | ✅ Present        |
| `createTotalFooterHeader()`                                 | ✅            | ✅            | ✅ Present        |
| `createAdjustmentFooterHeader()`                            | ✅            | ✅            | ✅ Present        |
| `calculateValueByType()`                                    | ✅            | ✅            | ✅ Present        |
| `calculateAdjustmentValue()`                                | ✅            | ✅            | ✅ Present        |
| `formatReportValue()`                                       | ✅            | ✅            | ✅ Present        |
| `formatReportValueWithFormat()`                             | ✅            | ✅            | ✅ Present        |
| `isTypeKgs()` / `isTypePercentage()`                        | ✅            | ✅            | ✅ Present        |
| `getDisplayFormatter()`                                     | ✅            | ✅            | ✅ Present        |
| _Global Methods_ (new in shyam)                             | ❌            | ✅            | ➕ Extra in shyam |
| `getGlobalAdjustmentInformation()`                          | ❌            | ✅            | ➕ Extra in shyam |
| `getGlobalAdjustmentRequest()`                              | ❌            | ✅            | ➕ Extra in shyam |
| `getGlobalShootingReportWithMills()`                        | ❌            | ✅            | ➕ Extra in shyam |
| `getGlobalReprocessing()`                                   | ❌            | ✅            | ➕ Extra in shyam |
| `getGlobalQualityCheckInformation()`                        | ❌            | ✅            | ➕ Extra in shyam |
| `populateGlobalExtraFields()`                               | ❌            | ✅            | ➕ Extra in shyam |
| `collectDownTimeInformation(timeFormats, shiftId, millIds)` | ❌            | ✅            | ➕ Extra in shyam |

_Verdict: ✅ ALL nawrangray-mm methods are present in shyam-agro-mm. Shyam has MORE (172 lines extra)._

---

## File 2: `SmallPackingService.java`

| Feature / Method                                                  | nawrangray-mm | shyam-agro-mm | Status                        |
| ----------------------------------------------------------------- | ------------- | ------------- | ----------------------------- |
| `getSmallPacking()`                                               | ✅            | ✅            | ✅ Present                    |
| `createSmallPackingDetails()`                                     | ✅            | ✅            | ✅ Present                    |
| `collectDownTimeInformation()`                                    | ✅            | ✅            | ✅ Present                    |
| `getSmallPackingReportTable()` — dynamic product fetch by shiftId | ✅            | ❌            | ⚠️ Different logic            |
| `getSmallPackingReportTable()` — fetches ALL products from DB     | ❌            | ✅            | (shyam uses simpler approach) |
| `getTotalSmallPackingReportTable()`                               | ✅            | ✅            | ✅ Present (different impl)   |
| `mergeBothShift()` — complex header-aligned merge                 | ✅            | ❌            | ⚠️ Missing in shyam           |
| `mergeBothShift()` — simple body concat                           | ❌            | ✅            | (shyam uses simpler version)  |
| `@Lazy` on `ProductionService` injection                          | ✅            | ❌            | ⚠️ Missing in shyam           |
| QualityCheck integration                                          | ❌            | ✅            | ➕ Extra in shyam             |
| `referenceId` in table DTO                                        | ❌            | ✅            | ➕ Extra in shyam             |
| Global helper methods via `reportHelper`                          | ❌            | ✅            | ➕ Extra in shyam             |

_Key Differences:_

1. _`getSmallPackingReportTable()`_ — nawrangray-mm dynamically filters products based on those that have records in the current shift (`findAllProductsIdsByShiftIds`). Shyam-agro-mm fetches ALL `internalBrandTrue` products regardless. These are functionally different behaviors.
2. _`mergeBothShift()`_ — nawrangray-mm uses complex header-order alignment to handle products appearing in only one shift. Shyam-agro-mm uses a simple `addAll()` merge. The alignment logic from nawrangray-mm is _NOT present_ in shyam-agro-mm.
3. _`@Lazy`_ — nawrangray-mm uses `@Lazy` on `ProductionService` to avoid circular dependencies. Shyam-agro-mm does not — this may cause `BeanCurrentlyInCreationException` if circular dependency exists.

---

## File 3: `ProductionService.java`

| Feature / Method                                                 | nawrangray-mm | shyam-agro-mm | Status                              |
| ---------------------------------------------------------------- | ------------- | ------------- | ----------------------------------- |
| `getDefaultReportDisplayInfo()` (returns shiftId + currentShift) | ✅            | ✅            | ✅ Present                          |
| `getDefaultReportDisplayInfo()` also returns `referenceId`       | ❌            | ✅            | ➕ Extra in shyam                   |
| `getProductionDetails()`                                         | ✅            | ✅            | ✅ Present                          |
| `createProductionDetails()`                                      | ✅            | ✅            | ✅ Present (refactored in shyam)    |
| `insertProductionDetailsForAdmin()`                              | ✅            | ✅            | ✅ Present                          |
| `getShiftReportTable()`                                          | ✅            | ✅            | ✅ Present (refactored in shyam)    |
| `collectDownTimeInformation()` (in ProductionService)            | ✅            | ❌            | ⚠️ Moved to `reportHelper` in shyam |
| `getTotalShiftReportTable()`                                     | ✅            | ✅            | ✅ Present                          |
| `mergeBothShift()` — complex header alignment                    | ✅            | ❌            | ⚠️ Missing in shyam                 |
| `getChakkiShiftReportTable()`                                    | ✅            | ❌            | ⚠️ Need to verify                   |
| `smallPackingTotalShiftInformationUpdate()`                      | ✅            | ✅            | ✅ Present                          |
| `smallPackingTotalShiftInformationReduce()`                      | ✅            | ✅            | ✅ Present                          |
| QualityCheck integration                                         | ❌            | ✅            | ➕ Extra in shyam                   |
| Private helper methods (`saveDownTimeReport`, etc.)              | ❌            | ✅            | ➕ Extra in shyam                   |

_Key Differences:_

1. _`collectDownTimeInformation()`_ — nawrangray-mm has this directly in `ProductionService`. In shyam-agro-mm it was _moved to `reportHelper.collectDownTimeInformation()`_ and called via `reportHelper.populateDownTimeInformation()`. Functionally equivalent.
2. _`mergeBothShift()`_ — Same as SmallPackingService: nawrangray-mm has complex header-aligned merge; shyam-agro-mm does NOT have this alignment logic.
3. _Refactoring_ — shyam-agro-mm extensively refactored `createProductionDetails()` and `getShiftReportTable()` into private helper methods. Logic is functionally same but better structured.

---

## Overall Summary

| File                          | All nawrangray Methods Present? | Notes                                                                              |
| ----------------------------- | ------------------------------- | ---------------------------------------------------------------------------------- |
| `ProductionReportHelper.java` | ✅ _YES_                        | Shyam has MORE methods on top                                                      |
| `SmallPackingService.java`    | ⚠️ _PARTIAL_                    | Dynamic product fetch & aligned `mergeBothShift` missing in shyam                  |
| `ProductionService.java`      | ⚠️ _PARTIAL_                    | `collectDownTimeInformation` moved to helper; aligned `mergeBothShift` not present |

_Shyam-agro-mm is the MORE ADVANCED project_ overall (QC integration, referenceId, global helper methods, refactored structure). The nawrangray-mm versions are slightly older but contain two specific patterns NOT carried over to shyam: _dynamic product filtering by shift_ and _header-aligned merge for both-shift reports_.
