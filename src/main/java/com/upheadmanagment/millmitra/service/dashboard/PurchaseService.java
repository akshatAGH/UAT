/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.ProductionTableDTO;
import com.upheadmanagment.millmitra.dto.WheatStockEntityDTO;
import com.upheadmanagment.millmitra.dto.dashboard.purchase.*;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.ShiftProperties;
import com.upheadmanagment.millmitra.entity.Shooting;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.repository.helper.InwardWeightSummery;
import com.upheadmanagment.millmitra.repository.helper.QCClaimSummery;
import com.upheadmanagment.millmitra.repository.helper.QualityCheckReportSummery;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.service.production.SmallPackingService;
import com.upheadmanagment.millmitra.service.purchase.WheatStockService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    public PurchaseDashboardResponse getPurchaseDashboard(Long millId, LocalDateTime userSelectedTime, int count) {
        PurchaseSummaryResponse purchaseSummaryToday = getPurchaseSummary(millId, 0, userSelectedTime);
        purchaseSummaryToday.setStartDate(null);
        purchaseSummaryToday.setEndDate(null);
        PurchaseSummaryResponse purchaseSummaryLastSevenDays = getPurchaseSummary(millId, count, userSelectedTime);
        TodayStockResponse todayStockResponse = getTodayStock(millId, userSelectedTime, count);
        ProductionResponse productionResponse = getProductionResponse(millId, userSelectedTime);
        ElectricityAndProductionSummery electricityAndProductionSummery = getElectricityUsage(millId, userSelectedTime);
        electricityAndProductionSummery.setTotalProductionInMT(productionResponse.getTotalProductionInMT());
        electricityAndProductionSummery.setTotalBranProducedInMT(productionResponse.getTotalBranProducedInMT());

        return new PurchaseDashboardResponse(
                productionResponse,
                purchaseSummaryToday,
                purchaseSummaryLastSevenDays,
                electricityAndProductionSummery,
                todayStockResponse,
                getQualityCheckReportSummery(userSelectedTime, count, millId)
        );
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

        // 3. Total Bran Produced
        BigDecimal totalBranProduced = productBagMappingRepo
                .findProductBagMappingIdsByProductNameContaining("Bran")
                .stream()
                .map(productIdWithBagSize -> {
                    // For each "Bran" type, aggregate both large & small packing for this day/shift.
                    BigDecimal largePacking = shiftReportRepo
                            .findAllByProductIdsAndMillAndShiftId(
                                    productIdWithBagSize.id(),
                                    millId,
                                    generalProductForDayShift.getShiftId())
                            .stream()
                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal smallPacking = smallPackingShiftReportRepo
                            .findAllByProductIdsAndMillAndShiftId(
                                    productIdWithBagSize.id(),
                                    millId,
                                    generalProductForDayShift.getShiftId())
                            .stream()
                            .map(sr -> sr.getQuantity().multiply(BigDecimal.valueOf(productIdWithBagSize.bagSize())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return largePacking.add(smallPacking);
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
                        userSelectedTime.toLocalDate().atStartOfDay(),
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
                                QualityCheckReportSummery::stateId,
                                Collectors.reducing(
                                        new QualityCheckReportSummery(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
                                        (a, b) -> new QualityCheckReportSummery(
                                                a.stateId() != 0L ? a.stateId() : b.stateId(),
                                                safeAverage(a.moisture(), b.moisture()),
                                                safeAverage(a.gluten(), b.gluten()),
                                                safeAverage(a.hectorLiter(), b.hectorLiter()),
                                                safeAverage(a.sedimentationValue(), b.sedimentationValue()),
                                                safeAverage(a.refraction(), b.refraction())
                                        )
                                )
                        ));


        Map<Long, QCClaimSummery> qcClaims = qCClaimRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate, millId)
                .stream()
                .collect(Collectors.groupingBy(
                        QCClaimSummery::stateId,
                        Collectors.reducing(
                                new QCClaimSummery(0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO),
                                (a, b) -> new QCClaimSummery(
                                        a.stateId() != 0L ? a.stateId() : b.stateId(),
                                        safeAverage(a.moisturePercentage(), b.moisturePercentage()),
                                        safeAverage(a.glutenPercentage(), b.glutenPercentage()),
                                        safeAverage(a.refractionPercentage(), b.refractionPercentage()),
                                        safeAverage(a.hectorLiterPercentage(), b.hectorLiterPercentage()),
                                        safeAverage(a.sedimentationValuePercentage(), b.sedimentationValuePercentage())
                                )
                        )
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
        if (Objects.nonNull(a) && Objects.nonNull(b))
            return a.add(b).divide(BigDecimal.valueOf(2), 3, RoundingMode.HALF_UP);
        else if (Objects.isNull(a) && Objects.nonNull(b)) return b;
        else if (Objects.nonNull(a)) return a;
        else return BigDecimal.ZERO;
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
