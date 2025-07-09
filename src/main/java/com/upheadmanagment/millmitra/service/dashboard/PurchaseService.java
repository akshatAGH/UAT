/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dashboard;

import com.upheadmanagment.millmitra.dto.dashboard.purchase.*;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import lombok.RequiredArgsConstructor;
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


    public PurchaseDashboardResponse getPurchaseDashboard(Long millId) {
        PurchaseSummaryResponse purchaseSummaryToday = getPurchaseSummary(millId, 0);
        PurchaseSummaryResponse purchaseSummaryLastSevenDays = getPurchaseSummary(millId, 7);
        return new PurchaseDashboardResponse(
                ProductionResponse.builder().build(), // Assuming ProductionResponse is built elsewhere
                purchaseSummaryToday,
                purchaseSummaryLastSevenDays,
                ElectricityUsage.builder().build(), // Assuming ElectricityUsage is built elsewhere
                TodayStockResponse.builder().build() // Assuming TodayStockResponse is built elsewhere
        );
    }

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

    private BigDecimal getMetricTonsValue(BigDecimal quantityInKg) {
        // Assuming 1 metric ton = 1000 kg, convert quantity to metric tons
        return quantityInKg.divide(BigDecimal.valueOf(1000), 3, RoundingMode.DOWN);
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
