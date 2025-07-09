/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dashboard;

import com.upheadmanagment.millmitra.dto.ProductionTableDTO;
import com.upheadmanagment.millmitra.dto.WheatStockEntityDTO;
import com.upheadmanagment.millmitra.dto.dashboard.purchase.*;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.service.ProductionService;
import com.upheadmanagment.millmitra.service.SmallPackingService;
import com.upheadmanagment.millmitra.service.WheatStockService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class PurchaseService {

    private final StateRepo stateRepo;
    private final SaudaBookRepo saudaBookRepo;
    private final WheatStockService wheatStockService;
    private final ProductionService productionService;
    private final SmallPackingService smallPackingService;


    public PurchaseDashboardResponse getPurchaseDashboard(Long millId) {
        PurchaseSummaryResponse purchaseSummaryToday = getPurchaseSummary(millId, 0);
        purchaseSummaryToday.setStartDate(null);
        purchaseSummaryToday.setEndDate(null);
        PurchaseSummaryResponse purchaseSummaryLastSevenDays = getPurchaseSummary(millId, 7);
        TodayStockResponse todayStockResponse = getTodayStock(millId);
        ProductionResponse productionResponse = getProductionResponse(millId);

        return new PurchaseDashboardResponse(
                productionResponse,
                purchaseSummaryToday,
                purchaseSummaryLastSevenDays,
                ElectricityUsage.builder().build(), // Assuming ElectricityUsage is built elsewhere
                todayStockResponse
        );
    }

    @SneakyThrows
    private ProductionResponse getProductionResponse(Long millId) {
        ProductionTableDTO smallPackagingForDayShift = smallPackingService.getSmallPackingReportTable(LocalDateTime.now(), Shift.DAY_SHIFT, "kgs", true, millId);
        ProductionTableDTO generalProductForDayShift = productionService.getShiftReportTable(LocalDateTime.now(), Shift.DAY_SHIFT, "kgs", true, millId);

        ProductionTableDTO smallPackagingForNightShift = smallPackingService.getSmallPackingReportTable(LocalDateTime.now(), Shift.NIGHT_SHIFT, "kgs", true, millId);
        ProductionTableDTO generalProductForNightShift = productionService.getShiftReportTable(LocalDateTime.now(), Shift.NIGHT_SHIFT, "kgs", true, millId);

        BigDecimal totalDayShift = calculateTotalFromFooters(smallPackagingForDayShift);
        totalDayShift = totalDayShift.add(calculateTotalFromFooters(generalProductForDayShift));

        BigDecimal totalNightShift = calculateTotalFromFooters(smallPackagingForNightShift);
        totalNightShift = totalNightShift.add(calculateTotalFromFooters(generalProductForNightShift));

        return ProductionResponse.builder()
                .dayShiftProductionInMT(getMetricTonsValue(totalDayShift).doubleValue())
                .nightShiftProductionInMT(getMetricTonsValue(totalNightShift).doubleValue())
                .totalProductionInMT(getMetricTonsValue(totalDayShift.add(totalNightShift)).doubleValue())
                .build();
    }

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
    private TodayStockResponse getTodayStock(Long millId) {
        WheatStockEntityDTO wheatStockEntityDTO = wheatStockService.getWheatStock(LocalDateTime.now(), List.of(millId));
        return TodayStockResponse.builder()
                .totalWheatStockInMT(getMetricTonsValue(Objects.requireNonNullElse(wheatStockEntityDTO.getTotal(), BigDecimal.ZERO)
                        .subtract(Objects.requireNonNullElse(wheatStockEntityDTO.getConsumed(), BigDecimal.ZERO))))
                .build();
    }

    /**
     * Retrieves the purchase summary for a given mill and number of days ago.
     *
     * @param millId  The ID of the mill.
     * @param daysAgo The number of days ago to consider for the summary.
     * @return A PurchaseSummaryResponse containing the summary data.
     */
    private PurchaseSummaryResponse getPurchaseSummary(Long millId, int daysAgo) {
        LocalDateTime startDay = LocalDate.now().minusDays(daysAgo).atStartOfDay();
        LocalDateTime endDay = LocalDate.now().atTime(LocalTime.MAX);

        List<State> allStates = stateRepo.findAllByDeletedFalse();

        List<RegionSummary> regionSummaries = allStates.stream()
                .map(state -> {
                    List<SaudaBook> saudaBooks = saudaBookRepo.findAllSummery(
                            millId,
                            startDay,
                            endDay,
                            List.of(SaudaStatus.CLOSED),  // Assuming only closed saudas are not needed
                            state.getId()
                    );

                    if (saudaBooks.isEmpty()) {
                        return null;
                    }

                    int totalTrucks = saudaBooks.stream()
                            .mapToInt(SaudaBook::getTruck)
                            .sum();

                    double totalQuantityInMT = saudaBooks.stream()
                            .map(SaudaBook::getQuantity)
                            .map(qty -> qty.multiply(BigDecimal.valueOf(100))) // convert to kg
                            .map(this::getMetricTonsValue)
                            .mapToDouble(BigDecimal::doubleValue)
                            .sum();

                    return RegionSummary.builder()
                            .regionName(state.getStateName())
                            .totalTrucks(totalTrucks)
                            .quantityInMetricTons(totalQuantityInMT)
                            .build();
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
     * Represents the response for the purchase dashboard, containing production data,
     * purchase summaries for today and the last seven days, electricity usage, and today's stock.
     *
     * @param production                   The production data for the mill.
     * @param purchaseSummaryToday         The purchase summary for today.
     * @param purchaseSummaryLastSevenDays The purchase summary for the last seven days.
     * @param electricityUsage             The electricity usage data.
     * @param todayStock                   The stock data for today.
     */
    public record PurchaseDashboardResponse(
            ProductionResponse production,
            PurchaseSummaryResponse purchaseSummaryToday,
            PurchaseSummaryResponse purchaseSummaryLastSevenDays,
            ElectricityUsage electricityUsage,
            TodayStockResponse todayStock
    ) {
    }
}
