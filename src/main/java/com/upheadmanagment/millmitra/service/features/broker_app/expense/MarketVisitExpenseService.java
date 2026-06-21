/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.features.broker_app.expense;

import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.MarketVisitExpenseDTO;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.Attendance;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.ExpenseConfiguration;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseConfigurationRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.AttendanceRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketVisitExpenseService extends BrokerAppBaseService {

    private final ExpenseRepo expenseRepo;
    private final ExpenseConfigurationRepo expenseConfigurationRepo;
    private final AttendanceRepo attendanceRepo;
    private final VisitRepo visitRepo;
    private final RoutesRepo routesRepo;

    public List<MarketVisitExpenseDTO> getMarketVisitExpenseSummary(Long salesPersonId, LocalDate from, LocalDate to) throws EntityNotFoundException {

        // Fetch expense configuration for the sales person
        ExpenseConfiguration config = expenseConfigurationRepo.findByUserIdAndDeletedFalse(salesPersonId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Expense configuration not found for user: " + salesPersonId));

        // Fetch all expenses in a single query (including all types to capture kms and modeOfTravel)
        List<Expense> allExpenses = expenseRepo.findByUserIdAndDateRange(salesPersonId, from, to);

        // Fetch all attendance records for the date range in a single query (OPTIMIZED - no N+1)
        List<Attendance> attendanceRecords = attendanceRepo.findByUserIdAndDateRange(salesPersonId, from, to);

        // Fetch all visits for the date range using existing query method
        // Convert date range to LocalDateTime
        LocalDateTime fromDateTime = from.atStartOfDay();
        LocalDateTime toDateTime = to.plusDays(1).atStartOfDay();
        Collection<Long> userIdCollection = List.of(salesPersonId);
        List<Visit> visits = visitRepo.findLatestVisitPerUserPerDay(userIdCollection, fromDateTime, toDateTime).stream()
                .filter(v -> !v.isDeleted())
                .toList();

        // Map attendance records by date for O(1) lookup
        Map<LocalDate, Attendance> attendanceByDate = attendanceRecords.stream()
                .filter(a -> a.getAttendanceDate() != null)
                .collect(Collectors.toMap(Attendance::getAttendanceDate, a -> a, (a1, a2) -> a1));

        // Group all expenses by date for total amount calculation
        Map<LocalDate, List<Expense>> expensesByDate = allExpenses.stream()
                .filter(exp -> exp.getExpenseDate() != null)
                .collect(Collectors.groupingBy(Expense::getExpenseDate));

        // Map travel expense by date for kms, mode of travel, and route lookup
        Map<LocalDate, Expense> travelExpenseByDate = allExpenses.stream()
                .filter(exp -> exp.getExpenseType() != null && exp.getExpenseType() == ExpenseType.TRAVEL_CONVEYANCE && exp.getExpenseDate() != null)
                .collect(Collectors.toMap(Expense::getExpenseDate, e -> e, (e1, e2) -> {
                    // If multiple travel expenses on same date, prefer the one with valid kms
                    if (e1.getKms() != null && e1.getKms() > 0) {
                        return e1;
                    }
                    return e2;
                }));

        // Group visits by date for O(1) lookup
        Map<LocalDate, List<Visit>> visitsByDate = visits.stream()
                .filter(v -> v.getVisitStart() != null)
                .collect(Collectors.groupingBy(v -> v.getVisitStart().toLocalDate()));

        // Get unique routes in one batch query (avoid N+1)
        // Include routeIds from expenses (expenses may have auto-resolved routeId)
        Set<Long> routeIds = new HashSet<>();


        // Add routeIds from expenses (may contain auto-resolved routeIds from fallback logic)
        allExpenses.stream()
                .map(Expense::getRouteId)
                .filter(Objects::nonNull)
                .forEach(routeIds::add);

        Map<Long, Routes> routesMap = routeIds.isEmpty() ?
                new HashMap<>() :
                routesRepo.findAllById(new ArrayList<>(routeIds)).stream()
                        .collect(Collectors.toMap(Routes::getId, r -> r));

        List<MarketVisitExpenseDTO> reportList = new ArrayList<>();

        // Iterate through each date in the range
        LocalDate currentDate = from;
        while (!currentDate.isAfter(to)) {
            Attendance attendance = attendanceByDate.get(currentDate);
            Expense travelExpense = travelExpenseByDate.get(currentDate);
            List<Expense> dayExpenses = expensesByDate.getOrDefault(currentDate, List.of());
            List<Visit> dayVisits = visitsByDate.getOrDefault(currentDate, new ArrayList<>());

            // Only create entry if there's attendance record (most important) or visits with expense
            if (attendance != null && (attendance.getCheckInTime() != null || attendance.getCheckOutTime() != null)) {
                MarketVisitExpenseDTO dto = new MarketVisitExpenseDTO();

                // 1. Set date and check-in/check-out times
                dto.setDate(currentDate);
                dto.setCheckInTime(attendance.getCheckInTime());
                dto.setCheckOutTime(attendance.getCheckOutTime());

                // Calculate marketHours: from check-in to last visit's visitEnd time
                if (!dayVisits.isEmpty() && attendance.getCheckInTime() != null) {
                    Visit lastVisit = dayVisits.stream()
                            .filter(v -> v.getVisitEnd() != null)
                            .max(Comparator.comparing(Visit::getVisitEnd))
                            .orElse(null);

                    if (lastVisit != null && lastVisit.getVisitEnd() != null) {
                        Duration marketDuration = Duration.between(
                                attendance.getCheckInTime().atDate(currentDate),
                                lastVisit.getVisitEnd()
                        );
                        long hours = marketDuration.toHours();
                        long minutes = marketDuration.toMinutesPart();
                        dto.setMarketHours(String.format("%d.%02d HRS", hours, minutes));
                    }
                }

                // 2. Calculate visitHours: total duration of all visits
                if (!dayVisits.isEmpty()) {
                    long totalMinutes = dayVisits.stream()
                            .filter(v -> v.getVisitStart() != null && v.getVisitEnd() != null)
                            .mapToLong(v -> Duration.between(v.getVisitStart(), v.getVisitEnd()).toMinutes())
                            .sum();

                    long hours = totalMinutes / 60;
                    long minutes = totalMinutes % 60;
                    dto.setVisitHours(String.format("%02d:%02d", hours, minutes));
                }

                // 3. Set route from expense details
                // Use the expense's auto-resolved routeId if available
                Routes selectedRoute = null;

                if (travelExpense != null && travelExpense.getRouteId() != null) {
                    selectedRoute = routesMap.get(travelExpense.getRouteId());
                }

                // Set the route DTO if a route was found
                if (selectedRoute != null) {
                    RoutesResponse routeDTO = modelMapper.map(selectedRoute, RoutesResponse.class);
                    dto.setRoute(routeDTO);
                    log.debug("Added route for date: {}, routeName: {}", currentDate, selectedRoute.getRouteName());
                }

                // 4. Set mode of travel and kms from travel expense
                if (travelExpense != null) {
                    if (travelExpense.getModeOfTravel() != null) {
                        dto.setModeOfTravel(travelExpense.getModeOfTravel().name());
                    }
                    if (travelExpense.getKms() != null) {
                        dto.setKms(travelExpense.getKms());
                    }
                }

                // 5. Total = sum of all expenses created on this day
                BigDecimal dayExpenseTotal = dayExpenses.stream()
                        .map(Expense::getAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .setScale(2, RoundingMode.HALF_UP);
                dto.setTotal(dayExpenseTotal);

                // Rate/KM = total expense ÷ kms (derived from actual claims, not config)
                if (dto.getKms() != null && dto.getKms() > 0 && dayExpenseTotal.compareTo(BigDecimal.ZERO) > 0) {
                    dto.setRatePerKm(dayExpenseTotal.divide(
                            BigDecimal.valueOf(dto.getKms()), 2, RoundingMode.HALF_UP));
                } else {
                    dto.setRatePerKm(BigDecimal.ZERO);
                }

                // Daily allowance from ExpenseConfiguration; grand total = expense total + DA
                if (config.getDailyAllowance() != null) {
                    dto.setDailyAllowance(config.getDailyAllowance());
                    BigDecimal grandTotal = dayExpenseTotal.add(config.getDailyAllowance())
                            .setScale(2, RoundingMode.HALF_UP);
                    dto.setGrandTotal(grandTotal);
                } else {
                    dto.setGrandTotal(dayExpenseTotal);
                }

                reportList.add(dto);
            }

            currentDate = currentDate.plusDays(1);
        }

        log.info("Generated market visit expense summary for user: {} from {} to {}, records: {}",
                salesPersonId, from, to, reportList.size());

        return reportList;
    }
}
