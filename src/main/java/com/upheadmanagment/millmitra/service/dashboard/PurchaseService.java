/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.*;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.record.AverageValues;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.record.ClaimValues;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.record.QCSummaries;
import com.upheadmanagment.millmitra.dto.request_response.inventory.WheatStockEntityDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionTableDTO;
import com.upheadmanagment.millmitra.entity.inward.GatePass;
import com.upheadmanagment.millmitra.entity.production.Shooting;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.entity.sync.WeightSync;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.repository.helper.InwardWeightSummery;
import com.upheadmanagment.millmitra.repository.helper.QCClaimSummery;
import com.upheadmanagment.millmitra.repository.helper.QualityCheckReportSummery;
import com.upheadmanagment.millmitra.repository.inward.GatePassRepo;
import com.upheadmanagment.millmitra.repository.inward.InwardWeightRepo;
import com.upheadmanagment.millmitra.repository.inward.QCClaimRepo;
import com.upheadmanagment.millmitra.repository.inward.QualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.production.ShiftReportRepo;
import com.upheadmanagment.millmitra.repository.production.ShootingRepo;
import com.upheadmanagment.millmitra.repository.production.SmallPackingShiftReportRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.setting.ShiftPropertiesRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.repository.sync.WeightSyncRepo;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.service.production.SmallPackingService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class PurchaseService {

    private final StateRepo stateRepo;
    private final SaudaBookRepo saudaBookRepo;
    private final WheatStockService wheatStockService;
    private final ProductionService productionService;
    private final SmallPackingService smallPackingService;
    private final ShiftReportRepo shiftReportRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final SmallPackingShiftReportRepo smallPackingShiftReportRepo;
    private final ShootingRepo shootingRepo;
    private final ObjectMapper objectMapper;
    private final ShiftPropertiesRepo shiftPropertiesRepo;
    private final QualityCheckReportRepo qualityCheckReportRepo;
    private final QCClaimRepo qCClaimRepo;
    private final InwardWeightRepo inwardWeightRepo;
    private final GatePassRepo gatePassRepo;
    private final WeightSyncRepo weightSyncRepo;

    public PurchaseDashboardResponse getPurchaseDashboard(Long millId, LocalDateTime userSelectedTime, int count) {
        // Execute ALL major operations in parallel - including quality check report
        CompletableFuture<PurchaseSummaryResponse> purchaseSummaryTodayFuture = CompletableFuture.supplyAsync(() -> {
            PurchaseSummaryResponse response = getPurchaseSummary(millId, 0, userSelectedTime);
            response.setStartDate(null);
            response.setEndDate(null);
            return response;
        });

        CompletableFuture<PurchaseSummaryResponse> purchaseSummaryLastSevenDaysFuture = CompletableFuture.supplyAsync(() ->
                getPurchaseSummary(millId, count, userSelectedTime));

        CompletableFuture<TodayStockResponse> todayStockResponseFuture = CompletableFuture.supplyAsync(() ->
                getTodayStockParallel(millId, userSelectedTime, count));

        CompletableFuture<ProductionResponse> productionResponseFuture = CompletableFuture.supplyAsync(() ->
                getProductionResponseParallel(millId, userSelectedTime));

        CompletableFuture<ElectricityAndProductionSummery> electricityAndProductionSummeryFuture = CompletableFuture.supplyAsync(() ->
                getElectricityUsage(millId, userSelectedTime));

        CompletableFuture<List<QCSummaries>> qualityCheckReportFuture = CompletableFuture.supplyAsync(() ->
                getQualityCheckReportSummeryParallel(userSelectedTime, count, millId));

        // Use thenCombine pattern for faster result merging
        CompletableFuture<PurchaseDashboardResponse> dashboardFuture = CompletableFuture.allOf(
                purchaseSummaryTodayFuture,
                purchaseSummaryLastSevenDaysFuture,
                todayStockResponseFuture,
                productionResponseFuture,
                electricityAndProductionSummeryFuture,
                qualityCheckReportFuture
        ).thenApply(v -> {
            // Get all results
            PurchaseSummaryResponse purchaseSummaryToday = purchaseSummaryTodayFuture.join();
            PurchaseSummaryResponse purchaseSummaryLastSevenDays = purchaseSummaryLastSevenDaysFuture.join();
            TodayStockResponse todayStockResponse = todayStockResponseFuture.join();
            ProductionResponse productionResponse = productionResponseFuture.join();
            ElectricityAndProductionSummery electricityAndProductionSummery = electricityAndProductionSummeryFuture.join();
            List<QCSummaries> qualityCheckReport = qualityCheckReportFuture.join();

            // Merge production data into electricity summary
            electricityAndProductionSummery.setTotalProductionInMT(productionResponse.getTotalProductionInMT());
            electricityAndProductionSummery.setTotalBranProducedInMT(productionResponse.getTotalBranProducedInMT());

            return new PurchaseDashboardResponse(
                    productionResponse,
                    purchaseSummaryToday,
                    purchaseSummaryLastSevenDays,
                    electricityAndProductionSummery,
                    todayStockResponse,
                    qualityCheckReport
            );
        });

        return dashboardFuture.join();
    }

    /**
     * Retrieves the electricity usage and production summary for a given mill and time.
     *
     * @param millId           The ID of the mill for which the electricity usage is to be calculated.
     * @param userSelectedTime The time for which the electricity usage is to be calculated.
     * @return ElectricityAndProductionSummery containing the total kilowatt used.
     * @implNote This method calculates the total kilowatt used based on the shootings recorded
     * @author SUNIT MAL
     * @since 14-07-25
     */
    @SneakyThrows
    private ElectricityAndProductionSummery getElectricityUsage(Long millId, LocalDateTime userSelectedTime) {
        String millJson = objectMapper.writeValueAsString(List.of(Objects.requireNonNullElse(millId, 0L)));
        List<Shooting> shootings = shootingRepo.findAllByCreatedAtBetween(
                userSelectedTime.toLocalDate().atStartOfDay(),
                userSelectedTime.toLocalDate().atTime(LocalTime.MAX),
                millJson
        );

        BigDecimal totalKilowattUsed = shootings.stream()
                .map(shooting ->
                        shooting.getMillBagsQuantity().values().stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)
                                .add(Objects.requireNonNullElse(shooting.getWholeMeal(), BigDecimal.ZERO)).add(Objects.requireNonNullElse(shooting.getCleaning(), BigDecimal.ZERO))
                                .add(Objects.requireNonNullElse(shooting.getLight(), BigDecimal.ZERO))

                )
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ElectricityAndProductionSummery.builder()
                .totalKilowattUsed(totalKilowattUsed.setScale(5, RoundingMode.HALF_UP).doubleValue())
                .build();
    }

//    /**
//     * Retrieves the production response for a given mill.
//     * This method calculates the total production for both day and night shifts,
//     * and the total bran produced, and returns it in a ProductionResponse object.
//     *
//     * @param millId The ID of the mill.
//     * @return A ProductionResponse containing production data.
//     */
//    @SneakyThrows
//    private ProductionResponse getProductionResponse(Long millId, LocalDateTime userSelectedTime) {
//        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(ShiftProperties.builder()
//                .toHour(LocalTime.MAX)
//                .build());
//        LocalDateTime currentDateTime = userSelectedTime.toLocalDate().atTime(shiftProperties.getToHour().minusSeconds(1));
//        ProductionTableDTO smallPackagingForDayShift = smallPackingService.getSmallPackingReportTable(currentDateTime, Shift.DAY_SHIFT, "kgs", true, millId);
//        ProductionTableDTO generalProductForDayShift = productionService.getShiftReportTable(currentDateTime, Shift.DAY_SHIFT, "kgs", true, millId);
//
//        ProductionTableDTO smallPackagingForNightShift = smallPackingService.getSmallPackingReportTable(currentDateTime, Shift.NIGHT_SHIFT, "kgs", true, millId);
//        ProductionTableDTO generalProductForNightShift = productionService.getShiftReportTable(currentDateTime, Shift.NIGHT_SHIFT, "kgs", true, millId);
//
//        BigDecimal totalDayShift = calculateTotalFromFooters(smallPackagingForDayShift);
//        totalDayShift = totalDayShift.add(calculateTotalFromFooters(generalProductForDayShift));
//
//        BigDecimal totalNightShift = calculateTotalFromFooters(smallPackagingForNightShift);
//        totalNightShift = totalNightShift.add(calculateTotalFromFooters(generalProductForNightShift));
//
//        BigDecimal totalBranProduced = productBagMappingRepo
//                .findProductBagMappingIdsByProductNameContaining("Bran")
//                .stream()
//                .map(productIdWithBagSize -> {
//                    BigDecimal largePacking = shiftReportRepo
//                            .findAllByProductIdsAndMillAndShiftId(
//                                    productIdWithBagSize.id(),
//                                    millId,
//                                    generalProductForDayShift.getShiftId()
//                            )
//                            .stream()
//                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize())))
//                            .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//                    BigDecimal smallPacking = smallPackingShiftReportRepo
//                            .findAllByProductIdsAndMillAndShiftId(
//                                    productIdWithBagSize.id(),
//                                    millId,
//                                    generalProductForDayShift.getShiftId()
//                            )
//                            .stream()
//                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize())))
//                            .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//                    return largePacking.add(smallPacking);
//                })
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        return ProductionResponse.builder()
//                .dayShiftProductionInMT(getMetricTonsValue(totalDayShift).doubleValue())
//                .nightShiftProductionInMT(getMetricTonsValue(totalNightShift).doubleValue())
//                .totalProductionInMT(getMetricTonsValue(totalDayShift.add(totalNightShift)).doubleValue())
//                .totalBranProducedInMT(getMetricTonsValue(totalBranProduced).doubleValue())
//                .build();
//    }

    /**
     * Retrieves the production response for a given mill and date.
     * <p>
     * Optimization:
     * - Current code is optimal for a single-day/shift computation.
     * - To further scale for N days, consider moving to batch queries in the underlying ProductionService and SmallPackingService
     * (i.e., fetch data for all required days/shifts at once, then map per day in memory).
     *
     * @param millId           The ID of the mill.
     * @param userSelectedTime The selected time for which production is calculated.
     * @return A ProductionResponse containing production data.
     */
    @SneakyThrows
    private ProductionResponse getProductionResponse(Long millId, LocalDateTime userSelectedTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse()
                .orElse(ShiftProperties.builder().toHour(LocalTime.MAX).build());
        LocalDateTime currentDateTime = userSelectedTime.toLocalDate().atTime(shiftProperties.getToHour().minusSeconds(1));

        // 1. Single-day fetches (current logic, efficient for individual dates)
        ProductionTableDTO smallPackagingForDayShift =
                smallPackingService.getSmallPackingReportTable(currentDateTime, Shift.DAY_SHIFT, "kgs", true, millId, null);
        ProductionTableDTO generalProductForDayShift =
                productionService.getShiftReportTable(currentDateTime, Shift.DAY_SHIFT, "kgs", true, millId, null);

        ProductionTableDTO smallPackagingForNightShift =
                smallPackingService.getSmallPackingReportTable(currentDateTime, Shift.NIGHT_SHIFT, "kgs", true, millId, null);
        ProductionTableDTO generalProductForNightShift =
                productionService.getShiftReportTable(currentDateTime, Shift.NIGHT_SHIFT, "kgs", true, millId, null);

        // 2. Aggregate totals
        BigDecimal totalDayShift = calculateTotalFromFooters(smallPackagingForDayShift)
                .add(calculateTotalFromFooters(generalProductForDayShift));

        BigDecimal totalNightShift = calculateTotalFromFooters(smallPackagingForNightShift)
                .add(calculateTotalFromFooters(generalProductForNightShift));

        // 3. Total Bran Produced (aggregating both day and night shifts)
        BigDecimal totalBranProduced = productBagMappingRepo
                .findProductBagMappingIdsByProductNameContaining("Bran")
                .stream()
                .map(productIdWithBagSize -> {
                    // For each "Bran" type, aggregate both large & small packing for both day and night shifts.
                    BigDecimal largePackingDay = shiftReportRepo
                            .findAllByProductIdsAndMillAndShiftId(
                                    productIdWithBagSize.id(),
                                    millId,
                                    generalProductForDayShift.getShiftId())
                            .stream()
                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize() != null ? productIdWithBagSize.bagSize() : 0.0)))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal largePackingNight = shiftReportRepo
                            .findAllByProductIdsAndMillAndShiftId(
                                    productIdWithBagSize.id(),
                                    millId,
                                    generalProductForNightShift.getShiftId())
                            .stream()
                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize() != null ? productIdWithBagSize.bagSize() : 0.0)))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal smallPackingDay = smallPackingShiftReportRepo
                            .findAllByProductIdsAndMillAndShiftId(
                                    productIdWithBagSize.id(),
                                    millId,
                                    generalProductForDayShift.getShiftId())
                            .stream()
                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize() != null ? productIdWithBagSize.bagSize() : 0.0)))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal smallPackingNight = smallPackingShiftReportRepo
                            .findAllByProductIdsAndMillAndShiftId(
                                    productIdWithBagSize.id(),
                                    millId,
                                    generalProductForNightShift.getShiftId())
                            .stream()
                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize() != null ? productIdWithBagSize.bagSize() : 0.0)))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return largePackingDay.add(largePackingNight).add(smallPackingDay).add(smallPackingNight);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 4. Build response object
        return ProductionResponse.builder()
                .dayShiftProductionInMT(getMetricTonsValue(totalDayShift).doubleValue())
                .nightShiftProductionInMT(getMetricTonsValue(totalNightShift).doubleValue())
                .totalProductionInMT(getMetricTonsValue(totalDayShift.add(totalNightShift)).doubleValue())
                .totalBranProducedInMT(getMetricTonsValue(totalBranProduced).doubleValue())
                .build();
    }


    /**
     * Calculates the total production from the footers of a given ProductionTableDTO.
     * This method sums up all the total amounts from the footer information.
     *
     * @param tableDTO The ProductionTableDTO containing footer information.
     * @return The total production amount as a BigDecimal.
     */
    private BigDecimal calculateTotalFromFooters(ProductionTableDTO tableDTO) {
        if (tableDTO == null || tableDTO.getFooterInformation() == null) return BigDecimal.ZERO;

        return tableDTO.getFooterInformation().stream()
                .flatMap(footer -> footer.getTotalAmounts().stream())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Retrieves the current stock of wheat for a given mill.
     * This method fetches the wheat stock for today and calculates the total stock
     * available in metric tons by subtracting the consumed stock from the total stock.
     *
     * @param millId The ID of the mill.
     * @return A TodayStockResponse containing the total wheat stock in metric tons.
     */
    @SneakyThrows
    private TodayStockResponse getTodayStock(Long millId, LocalDateTime userSelectedTime, int count) {
        BigDecimal pendingStock = inwardWeightRepo.findAllByCreatedAtBetweenAndDeletedFalseNative(
                        userSelectedTime,
                        millId,
                        List.of(SaudaStatus.UNLOADING_COMPLETE.name(), SaudaStatus.PAYMENT_COMPLETED.name())
                ).stream()
                .map(obj -> (BigDecimal) obj[1])
                .reduce(BigDecimal.ZERO, BigDecimal::add);


//        int dayCount = count;
//        double totalProduction = 0;
//        for (int i = 0; i < count; i++) {
//            double productionInKg = getProductionResponse(millId, userSelectedTime.minusDays(i)).getTotalProductionInMT();
//            totalProduction += getProductionResponse(millId, userSelectedTime.minusDays(i)).getTotalProductionInMT();
//            if (productionInKg <= 0) {
//                dayCount = dayCount - 1;
//            }
//        }
//
//        if (dayCount <= 0) {
//            dayCount = 1; // Avoid division by zero
//        }
        double totalProduction = 0;
        int validDays = 0;
        Map<LocalDateTime, ProductionResponse> cachedResponses = new HashMap<>();
        for (int i = 0; i < count; i++) {
            LocalDateTime day = userSelectedTime.minusDays(i);
            ProductionResponse pr = cachedResponses.computeIfAbsent(day, d -> getProductionResponse(millId, d));
            double productionInKg = pr.getTotalProductionInMT();
            totalProduction += productionInKg;
            if (productionInKg > 0) validDays++;
        }
        if (validDays <= 0) validDays = 1;

        WheatStockEntityDTO wheatStockEntityDTO = wheatStockService.getWheatStock(userSelectedTime, List.of(millId));
        return TodayStockResponse.builder()
                .pendingPurchaseQuantityInMT(getMetricTonsValue(pendingStock))
                .totalWheatStockInMT(getMetricTonsValue(Objects.requireNonNullElse(wheatStockEntityDTO.getTotal(), BigDecimal.ZERO)
                        .subtract(Objects.requireNonNullElse(wheatStockEntityDTO.getConsumed(), BigDecimal.ZERO))))
                .averageProductionInMT(totalProduction / validDays)
                .totalVehiclesParkedInsideFactory(countVehiclesParkedInsideFactory(millId))
                .build();
    }

    /**
     * Retrieves the purchase summary for a given mill and number of days ago.
     *
     * @param millId  The ID of the mill.
     * @param daysAgo The number of days ago to consider for the summary.
     * @return A PurchaseSummaryResponse containing the summary data.
     */
    private PurchaseSummaryResponse getPurchaseSummary(Long millId, int daysAgo, LocalDateTime userSelectedTime) {
        LocalDateTime startDay = userSelectedTime.minusDays(daysAgo).toLocalDate().atStartOfDay();
        LocalDateTime endDay = userSelectedTime.toLocalDate().atTime(LocalTime.MAX);

        List<State> allStates = stateRepo.findAllByDeletedFalse();
        List<RegionSummary> regionSummaries = allStates.parallelStream()
                .map(state -> {
                    List<SaudaBook> saudaBooks = saudaBookRepo.findAllSummery(
                            millId,
                            startDay,
                            endDay,
                            List.of(),  // Assuming only closed saudas are not needed
                            state.getId()
                    );

                    if (saudaBooks.isEmpty()) {
                        return null;
                    }

                    Map<Long, InwardWeightSummery> inwardWeightSummaries = inwardWeightRepo.findAllByCreatedAtBetweenAndDeletedFalseNative(
                            startDay,
                            endDay,
                            millId,
                            saudaBooks.stream().map(SaudaBook::getId).collect(Collectors.toList()),
                            List.of(SaudaStatus.UNLOADING_COMPLETE.name(), SaudaStatus.PAYMENT_COMPLETED.name())
                    ).stream().map(
                            obj -> new InwardWeightSummery(
                                    ((Number) obj[0]).longValue(),
                                    (BigDecimal) obj[1]
                            )
                    ).collect(Collectors.toMap(InwardWeightSummery::stateId, inwardWeightSummery -> inwardWeightSummery));


                    int totalTrucks = saudaBooks.stream()
                            .mapToInt(SaudaBook::getTruck)
                            .sum();

                    int totalDeliveredTruck = saudaBooks.stream()
                            .mapToInt(SaudaBook::getTruckDelivered)
                            .sum();

                    BigDecimal totalQuantityInMT = saudaBooks.stream()
                            .map(SaudaBook::getQuantity)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal deliveredQuantity = getMetricTonsValue(inwardWeightSummaries.getOrDefault(state.getId(), new InwardWeightSummery(state.getId(), BigDecimal.ZERO))
                            .netWeight());

                    RegionSummary regionSummary = RegionSummary.builder()
                            .regionName(state.getStateName())
                            .totalTrucks(totalTrucks)
                            .quantityInMetricTons(totalQuantityInMT.doubleValue())
                            .totalDueTrucks(totalTrucks - totalDeliveredTruck)
                            .totalDueInMetricTons(totalQuantityInMT.subtract(deliveredQuantity).setScale(3, RoundingMode.DOWN))
                            .build();
                    if (regionSummary.getTotalDueTrucks() <= 0) {
                        regionSummary.setTotalDueInMetricTons(BigDecimal.ZERO);
                    }
                    return regionSummary;
                })
                .filter(Objects::nonNull)
                .toList();

        return PurchaseSummaryResponse.builder()
                .startDate(startDay.toLocalDate())
                .endDate(endDay.toLocalDate())
                .regionSummaries(regionSummaries)
                .build();
    }

    /**
     * Converts a quantity in kilograms to metric tons.
     * 1 metric ton is equal to 1000 kilograms.
     *
     * @param quantityInKg The quantity in kilograms.
     * @return The equivalent quantity in metric tons, rounded down to three decimal places.
     */
    private BigDecimal getMetricTonsValue(BigDecimal quantityInKg) {
        // Assuming 1 metric ton = 1000 kg, convert quantity to metric tons
        return Objects.requireNonNullElse(quantityInKg, BigDecimal.ZERO).divide(BigDecimal.valueOf(1000), 3, RoundingMode.DOWN);
    }

    /**
     * Retrieves the quality check report summary for a given time and count of days.
     *
     * @param userSelectedTime The time selected by the user for the report.
     * @param count            The number of days to look back for the report.
     * @param millId           The ID of the mill for which the report is generated.
     * @return A list of QCSummaries containing the quality check report summaries for each state.
     * @implNote This method fetches quality check reports and claims for the specified time range,
     * @author SUNIT MAL
     * @since 14-07-25
     */
    @SneakyThrows
    private List<QCSummaries> getQualityCheckReportSummery(LocalDateTime userSelectedTime, int count, Long millId) {
        LocalDateTime startDate = userSelectedTime.toLocalDate().minusDays(count).atStartOfDay();
        LocalDateTime endDate = userSelectedTime.toLocalDate().atTime(LocalTime.MAX);
        String millJson = objectMapper.writeValueAsString(List.of(Objects.requireNonNullElse(millId, 0L)));
        Map<Long, QualityCheckReportSummery> qualityCheckReports =
                qualityCheckReportRepo.findAllByCreatedAtBetweenNative(startDate, endDate, millJson)
                        .stream()
                        .map(row -> new QualityCheckReportSummery(
                                row[0] != null ? ((Number) row[0]).longValue() : 0L,
                                (BigDecimal) Objects.requireNonNullElse(row[1], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[2], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[3], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[4], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[5], BigDecimal.ZERO)
                        ))
                        .collect(Collectors.groupingBy(
                                QualityCheckReportSummery::stateId
                        ))
                        .entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> calculateAverageReport(entry.getValue())
                        ));


        Map<Long, QCClaimSummery> qcClaims = qCClaimRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate, millId)
                .stream()
                .collect(Collectors.groupingBy(
                        QCClaimSummery::stateId
                ))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> calculateAverageClaim(entry.getValue())
                ));

        return qualityCheckReports.entrySet().parallelStream()
                .map(entry -> {
                    State state = stateRepo.findById(entry.getKey()).orElse(null);
                    if (state == null) return null;

                    QualityCheckReportSummery total = entry.getValue();
                    QCClaimSummery claim = qcClaims.getOrDefault(entry.getKey(), new QCClaimSummery(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));

                    return new QCSummaries(
                            state.getStateName(),
                            new AverageValues(
                                    total.moisture().setScale(3, RoundingMode.DOWN),
                                    total.gluten().setScale(3, RoundingMode.DOWN),
                                    total.refraction().setScale(3, RoundingMode.DOWN),
                                    total.hectorLiter().setScale(3, RoundingMode.DOWN),
                                    total.sedimentationValue().setScale(3, RoundingMode.DOWN)
                            ),
                            new ClaimValues(
                                    claim.moisturePercentage().setScale(3, RoundingMode.DOWN).doubleValue(),
                                    claim.glutenPercentage().setScale(3, RoundingMode.DOWN).doubleValue(),
                                    claim.refractionPercentage().setScale(3, RoundingMode.DOWN).doubleValue(),
                                    claim.hectorLiterPercentage().setScale(3, RoundingMode.DOWN).doubleValue(),
                                    claim.sedimentationValuePercentage().setScale(3, RoundingMode.DOWN).doubleValue()
                            )
                    );
                })
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Safely calculates the average of two BigDecimal values.
     * If both values are null, returns BigDecimal.ZERO.
     * If one value is null, returns the other value.
     * If both values are non-null, returns their average rounded to three decimal places.
     *
     * @param a The first BigDecimal value.
     * @param b The second BigDecimal value.
     * @return The average of the two values or BigDecimal.ZERO if both are null.
     * @author SUNIT MAL
     */
    private BigDecimal safeAverage(BigDecimal a, BigDecimal b) {
        if (Objects.nonNull(a) && Objects.nonNull(b)) {
            if (a.compareTo(BigDecimal.ZERO) == 0) return b;
            else if (b.compareTo(BigDecimal.ZERO) == 0) {
                return a;
            }
            return a.add(b).divide(BigDecimal.valueOf(2), 3, RoundingMode.DOWN);
        } else if (Objects.isNull(a) && Objects.nonNull(b)) return b;
        else if (Objects.nonNull(a)) return a;
        else return BigDecimal.ZERO;
    }

    /**
     * Parallel optimized version of getProductionResponse with maximum concurrency
     * Executes all shift data fetching and calculations concurrently for fastest performance
     */
    @SneakyThrows
    private ProductionResponse getProductionResponseParallel(Long millId, LocalDateTime userSelectedTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse()
                .orElse(ShiftProperties.builder().toHour(LocalTime.MAX).build());
        LocalDateTime currentDateTime = userSelectedTime.toLocalDate().atTime(shiftProperties.getToHour().minusSeconds(1));

        // Execute all shift data fetching in parallel with proper exception handling
        CompletableFuture<ProductionTableDTO> smallPackagingDayFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return smallPackingService.getSmallPackingReportTable(currentDateTime, Shift.DAY_SHIFT, "kgs", true, millId, null);
            } catch (Exception e) {
                log.error("Error fetching small packaging day shift data: {}", e.getMessage());
                return new ProductionTableDTO(); // Return empty DTO on error
            }
        });

        CompletableFuture<ProductionTableDTO> generalProductDayFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return productionService.getShiftReportTable(currentDateTime, Shift.DAY_SHIFT, "kgs", true, millId, null);
            } catch (Exception e) {
                log.error("Error fetching general product day shift data: {}", e.getMessage());
                return new ProductionTableDTO(); // Return empty DTO on error
            }
        });

        CompletableFuture<ProductionTableDTO> smallPackagingNightFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return smallPackingService.getSmallPackingReportTable(currentDateTime, Shift.NIGHT_SHIFT, "kgs", true, millId, null);
            } catch (Exception e) {
                log.error("Error fetching small packaging night shift data: {}", e.getMessage());
                return new ProductionTableDTO(); // Return empty DTO on error
            }
        });

        CompletableFuture<ProductionTableDTO> generalProductNightFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return productionService.getShiftReportTable(currentDateTime, Shift.NIGHT_SHIFT, "kgs", true, millId, null);
            } catch (Exception e) {
                log.error("Error fetching general product night shift data: {}", e.getMessage());
                return new ProductionTableDTO(); // Return empty DTO on error
            }
        });

        // Fetch bran products in parallel with correct type
        CompletableFuture<List<?>> branProductsFuture = CompletableFuture.supplyAsync(() ->
                productBagMappingRepo.findProductBagMappingIdsByProductNameContaining("Bran"));

        // Wait for all data to be available then process calculations in parallel
        return CompletableFuture.allOf(smallPackagingDayFuture, generalProductDayFuture,
                        smallPackagingNightFuture, generalProductNightFuture, branProductsFuture)
                .thenCompose(v -> {
                    // Get results
                    ProductionTableDTO smallPackagingForDayShift = smallPackagingDayFuture.join();
                    ProductionTableDTO generalProductForDayShift = generalProductDayFuture.join();
                    ProductionTableDTO smallPackagingForNightShift = smallPackagingNightFuture.join();
                    ProductionTableDTO generalProductForNightShift = generalProductNightFuture.join();
                    List<?> branProducts = branProductsFuture.join();

                    // Calculate totals in parallel
                    CompletableFuture<BigDecimal> dayShiftFuture = CompletableFuture.supplyAsync(() ->
                            calculateTotalFromFooters(smallPackagingForDayShift)
                                    .add(calculateTotalFromFooters(generalProductForDayShift)));

                    CompletableFuture<BigDecimal> nightShiftFuture = CompletableFuture.supplyAsync(() ->
                            calculateTotalFromFooters(smallPackagingForNightShift)
                                    .add(calculateTotalFromFooters(generalProductForNightShift)));

                    // Calculate bran production in parallel with error handling (aggregating both day and night shifts)
                    CompletableFuture<BigDecimal> branProductionFuture = CompletableFuture.supplyAsync(() ->
                            branProducts.parallelStream()
                                    .map(productIdWithBagSize -> {
                                        try {
                                            // Use reflection to access id() and bagSize() methods with proper type handling
                                            Long id = (Long) productIdWithBagSize.getClass().getMethod("id").invoke(productIdWithBagSize);
                                            Object bagSizeObj = productIdWithBagSize.getClass().getMethod("bagSize").invoke(productIdWithBagSize);

                                            // Handle Integer, Double (wrapper), and other Number types for bagSize
                                            int bagSize;
                                            if (bagSizeObj == null) {
                                                bagSize = 1; // Default fallback
                                            } else if (bagSizeObj instanceof Integer) {
                                                bagSize = (Integer) bagSizeObj;
                                            } else if (bagSizeObj instanceof Double) {
                                                bagSize = ((Double) bagSizeObj).intValue();
                                            } else if (bagSizeObj instanceof Number) {
                                                bagSize = ((Number) bagSizeObj).intValue();
                                            } else {
                                                bagSize = 1; // Default fallback
                                            }

                                            CompletableFuture<BigDecimal> largePackingDayFuture = CompletableFuture.supplyAsync(() ->
                                                    shiftReportRepo.findAllByProductIdsAndMillAndShiftId(id, millId, generalProductForDayShift.getShiftId())
                                                            .parallelStream()
                                                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(bagSize)))
                                                            .reduce(BigDecimal.ZERO, BigDecimal::add));

                                            CompletableFuture<BigDecimal> largePackingNightFuture = CompletableFuture.supplyAsync(() ->
                                                    shiftReportRepo.findAllByProductIdsAndMillAndShiftId(id, millId, generalProductForNightShift.getShiftId())
                                                            .parallelStream()
                                                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(bagSize)))
                                                            .reduce(BigDecimal.ZERO, BigDecimal::add));

                                            CompletableFuture<BigDecimal> smallPackingDayFuture = CompletableFuture.supplyAsync(() ->
                                                    smallPackingShiftReportRepo.findAllByProductIdsAndMillAndShiftId(id, millId, generalProductForDayShift.getShiftId())
                                                            .parallelStream()
                                                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(bagSize)))
                                                            .reduce(BigDecimal.ZERO, BigDecimal::add));

                                            CompletableFuture<BigDecimal> smallPackingNightFuture = CompletableFuture.supplyAsync(() ->
                                                    smallPackingShiftReportRepo.findAllByProductIdsAndMillAndShiftId(id, millId, generalProductForNightShift.getShiftId())
                                                            .parallelStream()
                                                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(bagSize)))
                                                            .reduce(BigDecimal.ZERO, BigDecimal::add));

                                            return largePackingDayFuture.join()
                                                    .add(largePackingNightFuture.join())
                                                    .add(smallPackingDayFuture.join())
                                                    .add(smallPackingNightFuture.join());
                                        } catch (Exception e) {
                                            log.error("Error processing bran product: {}", e.getMessage());
                                            return BigDecimal.ZERO;
                                        }
                                    })
                                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    );

                    // Combine all results
                    return CompletableFuture.allOf(dayShiftFuture, nightShiftFuture, branProductionFuture)
                            .thenApply(vv -> {
                                BigDecimal totalDayShift = dayShiftFuture.join();
                                BigDecimal totalNightShift = nightShiftFuture.join();
                                BigDecimal totalBranProduced = branProductionFuture.join();

                                return ProductionResponse.builder()
                                        .dayShiftProductionInMT(getMetricTonsValue(totalDayShift).doubleValue())
                                        .nightShiftProductionInMT(getMetricTonsValue(totalNightShift).doubleValue())
                                        .totalProductionInMT(getMetricTonsValue(totalDayShift.add(totalNightShift)).doubleValue())
                                        .totalBranProducedInMT(getMetricTonsValue(totalBranProduced).doubleValue())
                                        .build();
                            });
                }).join();
    }

    /**
     * Parallel optimized version of getTodayStock with concurrent data fetching
     */
    @SneakyThrows
    private TodayStockResponse getTodayStockParallel(Long millId, LocalDateTime userSelectedTime, int count) {
        // Execute multiple database operations in parallel
        CompletableFuture<BigDecimal> pendingStockFuture = CompletableFuture.supplyAsync(() ->
                inwardWeightRepo.findAllByCreatedAtBetweenAndDeletedFalseNative(
                                userSelectedTime,
                                millId,
                                List.of(SaudaStatus.UNLOADING_COMPLETE.name(), SaudaStatus.PAYMENT_COMPLETED.name())
                        ).parallelStream()
                        .map(obj -> (BigDecimal) obj[1])
                        .reduce(BigDecimal.ZERO, BigDecimal::add));

        CompletableFuture<WheatStockEntityDTO> wheatStockFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return wheatStockService.getWheatStock(userSelectedTime, List.of(millId));
            } catch (Exception e) {
                log.error("Error fetching wheat stock: {}", e.getMessage());
                return new WheatStockEntityDTO(); // Return empty DTO on error
            }
        });

        // Calculate average production in parallel for multiple days
        CompletableFuture<Double> averageProductionFuture = CompletableFuture.supplyAsync(() -> {
            List<CompletableFuture<Double>> productionFutures = new ArrayList<>();

            for (int i = 0; i < count; i++) {
                LocalDateTime day = userSelectedTime.minusDays(i);
                productionFutures.add(CompletableFuture.supplyAsync(() ->
                        getProductionResponse(millId, day).getTotalProductionInMT()));
            }

            List<Double> productions = productionFutures.stream()
                    .map(CompletableFuture::join)
                    .toList();

            double totalProduction = productions.stream().mapToDouble(Double::doubleValue).sum();
            long validDays = productions.stream().filter(p -> p > 0).count();

            return validDays > 0 ? totalProduction / validDays : 0.0;
        });

        // Wait for all operations and build response
        return CompletableFuture.allOf(pendingStockFuture, wheatStockFuture, averageProductionFuture)
                .thenApply(v -> {
                    BigDecimal pendingStock = pendingStockFuture.join();
                    WheatStockEntityDTO wheatStockEntityDTO = wheatStockFuture.join();
                    Double averageProduction = averageProductionFuture.join();

                    return TodayStockResponse.builder()
                            .pendingPurchaseQuantityInMT(getMetricTonsValue(pendingStock))
                            .totalWheatStockInMT(getMetricTonsValue(
                                    Objects.requireNonNullElse(wheatStockEntityDTO.getTotal(), BigDecimal.ZERO)
                                            .subtract(Objects.requireNonNullElse(wheatStockEntityDTO.getConsumed(), BigDecimal.ZERO))))
                            .averageProductionInMT(averageProduction)
                            .totalVehiclesParkedInsideFactory(countVehiclesParkedInsideFactory(millId))
                            .build();
                }).join();
    }

    @SneakyThrows
    private long countVehiclesParkedInsideFactory(Long millId) {
        String millsJson = objectMapper.writeValueAsString(List.of(Objects.requireNonNullElse(millId, 0L)));
        return gatePassRepo.findTruckInfoByDeletedFalseAndAssociatedMillIdsIn(millsJson).stream()
                .filter(gatePass -> resolveExitDateTime(gatePass) == null)
                .count();
    }

    private LocalDateTime resolveExitDateTime(GatePassRepo.GatePassTruckInfo gatePass) {
        if (gatePass == null) {
            return null;
        }
        if (gatePass.getExitDateTime() != null) {
            return gatePass.getExitDateTime();
        }
        if (gatePass.getTruckNumber() == null || gatePass.getTruckNumber().isBlank()) {
            return null;
        }
        LocalDateTime from = Objects.requireNonNullElse(
                Objects.requireNonNullElse(gatePass.getInTime(), gatePass.getArrivalDate()),
                Objects.requireNonNullElse(gatePass.getCreatedAt(), LocalDateTime.now().minusYears(1))
        );
        return weightSyncRepo
                .findTopByTruckNumberIgnoreCaseAndTimestampGreaterThanEqualAndTareWeightGreaterThanAndDeletedFalseOrderByTimestampDesc(
                        gatePass.getTruckNumber().trim(),
                        from,
                        BigDecimal.ZERO
                )
                .map(WeightSync::getTimestamp)
                .orElse(null);
    }

    /**
     * Parallel optimized version of getQualityCheckReportSummery with concurrent database operations
     */
    @SneakyThrows
    private List<QCSummaries> getQualityCheckReportSummeryParallel(LocalDateTime userSelectedTime, int count, Long millId) {
        LocalDateTime startDate = userSelectedTime.toLocalDate().minusDays(count).atStartOfDay();
        LocalDateTime endDate = userSelectedTime.toLocalDate().atTime(LocalTime.MAX);
        String millJson = objectMapper.writeValueAsString(List.of(Objects.requireNonNullElse(millId, 0L)));

        // Execute database queries in parallel
        CompletableFuture<Map<Long, QualityCheckReportSummery>> qualityReportsFuture = CompletableFuture.supplyAsync(() ->
                qualityCheckReportRepo.findAllByCreatedAtBetweenNative(startDate, endDate, millJson)
                        .parallelStream()
                        .map(row -> new QualityCheckReportSummery(
                                row[0] != null ? ((Number) row[0]).longValue() : 0L,
                                (BigDecimal) Objects.requireNonNullElse(row[1], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[2], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[3], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[4], BigDecimal.ZERO),
                                (BigDecimal) Objects.requireNonNullElse(row[5], BigDecimal.ZERO)
                        ))
                        .collect(Collectors.groupingBy(
                                QualityCheckReportSummery::stateId
                        ))
                        .entrySet().parallelStream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> calculateAverageReport(entry.getValue())
                        )));

        CompletableFuture<Map<Long, QCClaimSummery>> qcClaimsFuture = CompletableFuture.supplyAsync(() ->
                qCClaimRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate, millId)
                        .parallelStream()
                        .collect(Collectors.groupingBy(
                                QCClaimSummery::stateId
                        ))
                        .entrySet().parallelStream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> calculateAverageClaim(entry.getValue())
                        )));

        // Process results in parallel
        return CompletableFuture.allOf(qualityReportsFuture, qcClaimsFuture)
                .thenApply(v -> {
                    Map<Long, QualityCheckReportSummery> qualityCheckReports = qualityReportsFuture.join();
                    Map<Long, QCClaimSummery> qcClaims = qcClaimsFuture.join();

                    return qualityCheckReports.entrySet().parallelStream()
                            .map(entry -> {
                                State state = stateRepo.findById(entry.getKey()).orElse(null);
                                if (state == null) return null;

                                QualityCheckReportSummery total = entry.getValue();
                                QCClaimSummery claim = qcClaims.getOrDefault(entry.getKey(),
                                        new QCClaimSummery(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));

                                return new QCSummaries(
                                        state.getStateName(),
                                        new AverageValues(
                                                total.moisture(),
                                                total.gluten(),
                                                total.refraction(),
                                                total.hectorLiter(),
                                                total.sedimentationValue()
                                        ),
                                        new ClaimValues(
                                                claim.moisturePercentage().doubleValue(),
                                                claim.glutenPercentage().doubleValue(),
                                                claim.refractionPercentage().doubleValue(),
                                                claim.hectorLiterPercentage().doubleValue(),
                                                claim.sedimentationValuePercentage().doubleValue()
                                        )
                                );
                            })
                            .filter(Objects::nonNull)
                            .toList();
                }).join();
    }

    private QualityCheckReportSummery calculateAverageReport(List<QualityCheckReportSummery> reports) {
        if (reports == null || reports.isEmpty()) {
            return new QualityCheckReportSummery(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        Long stateId = reports.get(0).stateId();
        BigDecimal moistureSum = BigDecimal.ZERO;
        int moistureCount = 0;
        BigDecimal glutenSum = BigDecimal.ZERO;
        int glutenCount = 0;
        BigDecimal hectorLiterSum = BigDecimal.ZERO;
        int hectorLiterCount = 0;
        BigDecimal sedimentationSum = BigDecimal.ZERO;
        int sedimentationCount = 0;
        BigDecimal refractionSum = BigDecimal.ZERO;
        int refractionCount = 0;

        for (QualityCheckReportSummery r : reports) {
            if (r.moisture() != null && r.moisture().compareTo(BigDecimal.ZERO) > 0) {
                moistureSum = moistureSum.add(r.moisture());
                moistureCount++;
            }
            if (r.gluten() != null && r.gluten().compareTo(BigDecimal.ZERO) > 0) {
                glutenSum = glutenSum.add(r.gluten());
                glutenCount++;
            }
            if (r.hectorLiter() != null && r.hectorLiter().compareTo(BigDecimal.ZERO) > 0) {
                hectorLiterSum = hectorLiterSum.add(r.hectorLiter());
                hectorLiterCount++;
            }
            if (r.sedimentationValue() != null && r.sedimentationValue().compareTo(BigDecimal.ZERO) > 0) {
                sedimentationSum = sedimentationSum.add(r.sedimentationValue());
                sedimentationCount++;
            }
            if (r.refraction() != null && r.refraction().compareTo(BigDecimal.ZERO) > 0) {
                refractionSum = refractionSum.add(r.refraction());
                refractionCount++;
            }
        }

        return new QualityCheckReportSummery(
                stateId,
                moistureCount > 0 ? moistureSum.divide(BigDecimal.valueOf(moistureCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                glutenCount > 0 ? glutenSum.divide(BigDecimal.valueOf(glutenCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                hectorLiterCount > 0 ? hectorLiterSum.divide(BigDecimal.valueOf(hectorLiterCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                sedimentationCount > 0 ? sedimentationSum.divide(BigDecimal.valueOf(sedimentationCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                refractionCount > 0 ? refractionSum.divide(BigDecimal.valueOf(refractionCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO
        );
    }

    private QCClaimSummery calculateAverageClaim(List<QCClaimSummery> claims) {
        if (claims == null || claims.isEmpty()) {
            return new QCClaimSummery(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        Long stateId = claims.get(0).stateId();
        BigDecimal moistureSum = BigDecimal.ZERO;
        int moistureCount = 0;
        BigDecimal glutenSum = BigDecimal.ZERO;
        int glutenCount = 0;
        BigDecimal refractionSum = BigDecimal.ZERO;
        int refractionCount = 0;
        BigDecimal hectorLiterSum = BigDecimal.ZERO;
        int hectorLiterCount = 0;
        BigDecimal sedimentationSum = BigDecimal.ZERO;
        int sedimentationCount = 0;

        for (QCClaimSummery c : claims) {
            if (c.moisturePercentage() != null && c.moisturePercentage().compareTo(BigDecimal.ZERO) > 0) {
                moistureSum = moistureSum.add(c.moisturePercentage());
                moistureCount++;
            }
            if (c.glutenPercentage() != null && c.glutenPercentage().compareTo(BigDecimal.ZERO) > 0) {
                glutenSum = glutenSum.add(c.glutenPercentage());
                glutenCount++;
            }
            if (c.refractionPercentage() != null && c.refractionPercentage().compareTo(BigDecimal.ZERO) > 0) {
                refractionSum = refractionSum.add(c.refractionPercentage());
                refractionCount++;
            }
            if (c.hectorLiterPercentage() != null && c.hectorLiterPercentage().compareTo(BigDecimal.ZERO) > 0) {
                hectorLiterSum = hectorLiterSum.add(c.hectorLiterPercentage());
                hectorLiterCount++;
            }
            if (c.sedimentationValuePercentage() != null && c.sedimentationValuePercentage().compareTo(BigDecimal.ZERO) > 0) {
                sedimentationSum = sedimentationSum.add(c.sedimentationValuePercentage());
                sedimentationCount++;
            }
        }

        return new QCClaimSummery(
                stateId,
                moistureCount > 0 ? moistureSum.divide(BigDecimal.valueOf(moistureCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                glutenCount > 0 ? glutenSum.divide(BigDecimal.valueOf(glutenCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                refractionCount > 0 ? refractionSum.divide(BigDecimal.valueOf(refractionCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                hectorLiterCount > 0 ? hectorLiterSum.divide(BigDecimal.valueOf(hectorLiterCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO,
                sedimentationCount > 0 ? sedimentationSum.divide(BigDecimal.valueOf(sedimentationCount), 3, RoundingMode.DOWN) : BigDecimal.ZERO
        );
    }

    /**
     * Represents the response for the purchase dashboard, containing production data,
     * purchase summaries for today and the last seven days, electricity usage, and today's stock.
     *
     * @param production                      The production data for the mill.
     * @param purchaseSummaryToday            The purchase summary for today.
     * @param purchaseSummaryLastSevenDays    The purchase summary for the last seven days.
     * @param electricityAndProductionSummery The electricity usage data.
     * @param todayStock                      The stock data for today.
     */
    public record PurchaseDashboardResponse(
            ProductionResponse production,
            PurchaseSummaryResponse purchaseSummaryToday,
            PurchaseSummaryResponse purchaseSummaryLastSevenDays,
            ElectricityAndProductionSummery electricityAndProductionSummery,
            TodayStockResponse todayStock,
            List<QCSummaries> qualityCheckSummery
    ) {
    }
}
