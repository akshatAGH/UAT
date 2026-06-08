/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.features.broker_app.expense;

import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.MarketVisitExpenseDTO;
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
public class MarketVisitExpenseService {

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

        // Map expense records by date for O(1) lookup - now includes all expenses with valid dates
        Map<LocalDate, Expense> expenseByDate = allExpenses.stream()
                .filter(exp -> exp.getExpenseType() != null && exp.getExpenseType() == ExpenseType.TRAVEL_CONVEYANCE && exp.getExpenseDate() != null)
                .collect(Collectors.toMap(Expense::getExpenseDate, e -> e, (e1, e2) -> {
                    // If multiple expenses on same date, prefer the one with valid kms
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
        // Include routeIds from both visits AND expenses (expenses may have auto-resolved routeId)
        Set<Long> routeIds = new HashSet<>();

        // Add routeIds from visits
        visits.stream()
                .map(Visit::getRouteId)
                .filter(Objects::nonNull)
                .forEach(routeIds::add);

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
            Expense expense = expenseByDate.get(currentDate);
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

                // 3. Set marketVisited from route name(s)
                // Priority 1: Use route names from visits
                // Priority 2: If no visits with routes, use the expense's auto-resolved routeId
                if (!dayVisits.isEmpty()) {
                    String marketVisited = dayVisits.stream()
                            .filter(v -> v.getRouteId() != null)
                            .map(v -> routesMap.get(v.getRouteId()))
                            .filter(Objects::nonNull)
                            .map(Routes::getRouteName)
                            .distinct()
                            .collect(Collectors.joining(" / "));

                    if (!marketVisited.isEmpty()) {
                        dto.setMarketVisited(marketVisited);
                    }
                    // If no route names from visits, try expense's auto-resolved routeId
                    else if (expense != null && expense.getRouteId() != null) {
                        Routes route = routesMap.get(expense.getRouteId());
                        if (route != null && route.getRouteName() != null) {
                            dto.setMarketVisited(route.getRouteName());
                        }
                    }
                }
                // If no dayVisits but expense has auto-resolved routeId, use it
                else if (expense != null && expense.getRouteId() != null) {
                    Routes route = routesMap.get(expense.getRouteId());
                    if (route != null && route.getRouteName() != null) {
                        dto.setMarketVisited(route.getRouteName());
                    }
                }

                // 4. Set mode of travel and kms from Expense
                if (expense != null) {
                    // Convert ModeOfTravel enum to String
                    if (expense.getModeOfTravel() != null) {
                        dto.setModeOfTravel(expense.getModeOfTravel().name());
                    }
                    if (expense.getKms() != null) {
                        dto.setKms(expense.getKms());
                    }
                }

                // 5. Set rate/km and calculate totals from ExpenseConfiguration
                if (config.getRatePerKm() != null) {
                    dto.setRatePerKm(config.getRatePerKm());

                    // Calculate travel reimbursement: kms × ratePerKm
                    if (dto.getKms() != null && dto.getKms() > 0) {
                        BigDecimal travelTotal = BigDecimal.valueOf(dto.getKms())
                                .multiply(config.getRatePerKm())
                                .setScale(2, RoundingMode.HALF_UP);
                        dto.setTotal(travelTotal);
                    } else {
                        dto.setTotal(BigDecimal.ZERO);
                    }
                } else {
                    // Default total to zero if no rate configured
                    dto.setTotal(BigDecimal.ZERO);
                }

                // Set daily allowance from ExpenseConfiguration
                if (config.getDailyAllowance() != null) {
                    dto.setDailyAllowance(config.getDailyAllowance());

                    // Calculate grand total: travel total + daily allowance
                    BigDecimal travelTotal = dto.getTotal() != null ? dto.getTotal() : BigDecimal.ZERO;
                    BigDecimal grandTotal = travelTotal.add(config.getDailyAllowance())
                            .setScale(2, RoundingMode.HALF_UP);
                    dto.setGrandTotal(grandTotal);
                } else {
                    dto.setGrandTotal(dto.getTotal() != null ? dto.getTotal() : BigDecimal.ZERO);
                }

                reportList.add(dto);
                log.debug("Added expense for date: {}, marketVisited: {}", currentDate, dto.getMarketVisited());
            }

            currentDate = currentDate.plusDays(1);
        }

        log.info("Generated market visit expense summary for user: {} from {} to {}, records: {}",
                salesPersonId, from, to, reportList.size());

        return reportList;
    }
}
