/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.expense;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseSummary;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.ExpenseStatus;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseService extends BrokerAppBaseService {

    private final ExpenseRepo expenseRepo;
    private final VisitRepo visitRepo;
    private final RoutesRepo routesRepo;

    public ExpenseResponse createExpense(ExpenseRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        Expense entity = modelMapper.map(request, Expense.class);
        entity.setDeleted(false);
        entity.setUserId(user.getId());
        entity.setExpenseStatus(ExpenseStatus.PENDING);
        if (Objects.isNull(request.getExpenseType())) {
            entity.setExpenseType(ExpenseType.OTHER_EXPENSES);
        }
        
        // Apply fallback logic to determine routeId if not provided
        // This uses visit coordinates to find the best matching route
        if (entity.getRouteId() == null) {
            entity.setRouteId(resolveRouteId(request, user.getId()));
        }
        
        Expense saved = expenseRepo.save(entity);
        return mapToDTO(saved, user);
    }

    public ExpenseResponse updateExpense(ExpenseRequest request) throws EntityNotFoundException {
        Expense entity = expenseRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getExpenseDate(), entity::setExpenseDate);
        PartialUpdateUtil.updateIfNotNull(request.getExpenseType(), entity::setExpenseType);
        PartialUpdateUtil.updateIfNotNull(request.getAmount(), entity::setAmount);
        PartialUpdateUtil.updateIfNotNull(request.getRemarks(), entity::setRemarks);
        PartialUpdateUtil.updateIfNotNull(request.getImageUrl(), entity::setImageUrl);
        PartialUpdateUtil.updateIfNotNull(request.getModeOfTravel(), entity::setModeOfTravel);
        PartialUpdateUtil.updateIfNotNull(request.getKms(), entity::setKms);
        Expense updated = expenseRepo.save(entity);
        return mapToDTO(updated, null);
    }

    @Transactional
    public ExpenseResponse approveOrRejectExpense(Long expenseId, ExpenseStatus status) throws EntityNotFoundException, InvalidArgumentException, AppException {
        boolean isAdminOrSaleHead = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());

        if (!isAdminOrSaleHead) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.access.denied.message", null));
        }
        if (status != ExpenseStatus.APPROVED && status != ExpenseStatus.REJECTED) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.invalid.argument.message", null));
        }
        Expense entity = expenseRepo.findByIdAndDeletedFalse(expenseId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        if (entity.getExpenseStatus() != ExpenseStatus.PENDING) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("expense.already.processed.message", null));
        }

        entity.setExpenseStatus(status);
        entity.setUpdatedAt(LocalDateTime.now());
        entity.setUpdatedBy(userAuthProvider.getUser().getId());

        Expense updated = expenseRepo.save(entity);

        User expenseOwner = userRepo.findById(entity.getUserId()).orElse(null);
        return mapToDTO(updated, expenseOwner);
    }

    public List<ExpenseResponse> getAllExpenses(ExpenseStatus expenseStatus, Long userId) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        boolean isAdminOrSaleHead =
                userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                        userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());

        Long effectiveUserId;

        if (isAdminOrSaleHead) {
            effectiveUserId = userId;
        } else {
            if (userId != null && !userId.equals(user.getId())) {
                throw new InvalidArgumentException(massagesUtil.languageProcess("global.invalid.argument.message", null));
            }
            effectiveUserId = user.getId();
        }

        List<Expense> expenses = expenseRepo.findAllWithFilters(effectiveUserId, expenseStatus);
        Set<Long> userIds = new HashSet<>();
        for (Expense expense : expenses) {
            userIds.add(expense.getUserId());
        }
        List<Long> userIdList = userIds.stream().toList();
        List<User> users = userRepo.findByIdInAndDeletedFalse(userIdList);
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));
        return expenses.stream()
                .map(expense -> mapToDTO(expense, userMap.get(expense.getUserId())))
                .toList();
    }

    public ExpenseSummary getExpenseSummary() throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();

        boolean isAdminOrSaleHead =
                userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                        userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name());

        Long effectiveUserId = isAdminOrSaleHead ? null : user.getId();

        List<Object[]> rows = expenseRepo.getExpenseSummary(effectiveUserId);

        BigDecimal pending = BigDecimal.ZERO;
        BigDecimal approved = BigDecimal.ZERO;

        for (Object[] row : rows) {
            if (row.length != 2) continue;
            ExpenseStatus status = (ExpenseStatus) row[0];
            BigDecimal amount = (BigDecimal) row[1];

            if (status == ExpenseStatus.PENDING) pending = amount;
            if (status == ExpenseStatus.APPROVED) approved = amount;
        }
        List<ExpenseResponse> expenseResponses = getAllExpenses(ExpenseStatus.PENDING, effectiveUserId).stream().collect(
                Collectors.collectingAndThen(
                        Collectors.groupingBy(
                                ExpenseResponse::getExpenseType,
                                Collectors.reducing(
                                        BigDecimal.ZERO,
                                        ExpenseResponse::getAmount,
                                        BigDecimal::add
                                )
                        ), map -> {
                            List<ExpenseResponse> summaries = new ArrayList<>();
                            for (Map.Entry<ExpenseType, BigDecimal> entry : map.entrySet()) {
                                ExpenseResponse summary = new ExpenseResponse();
                                summary.setExpenseType(entry.getKey());
                                summary.setAmount(entry.getValue());
                                summaries.add(summary);
                            }
                            return summaries;
                        }
                )
        );

        return ExpenseSummary.builder()
                .totalExpenses(pending.add(approved))
                .pendingReimbursement(pending)
                .reimbursed(approved)
                .expenses(expenseResponses)
                .build();
    }

    // ==========================
    // ===== Helper Methods =====
    // ==========================

    /**
     * Resolves route ID using fallback logic based on visit coordinates:
     * 1. If visitId is provided, extract route from that visit via coordinates matching
     * 2. If visitId is null, find last closing visit of the expense date and match coordinates to route
     * 3. Uses Haversine distance formula to match coordinates to route's geofence
     */
    private Long resolveRouteId(ExpenseRequest request, Long userId) {
        try {
            // Priority 1: If visitId is provided, use it to get visit coordinates and find matching route
            if (request.getVisitId() != null) {
                Visit visit = visitRepo.findByIdAndDeletedFalse(request.getVisitId()).orElse(null);
                if (visit != null && visit.getLatitude() != null && visit.getLongitude() != null) {
                    Long matchedRouteId = findRouteByCoordinates(visit.getLatitude(), visit.getLongitude());
                    if (matchedRouteId != null) {
                        log.debug("Resolved routeId {} from visitId {} coordinates ({}, {})",
                                matchedRouteId, request.getVisitId(), visit.getLatitude(), visit.getLongitude());
                        return matchedRouteId;
                    }
                }
            }

            // Priority 2: Find last closing visit of that day by collecting visit information and matching coordinates
            LocalDate expenseDate = request.getExpenseDate() != null ? request.getExpenseDate() : LocalDate.now();
            Visit lastVisitOfDay = findLastClosingVisitOfDay(userId, expenseDate);

            if (lastVisitOfDay != null && lastVisitOfDay.getLatitude() != null && lastVisitOfDay.getLongitude() != null) {
                Long matchedRouteId = findRouteByCoordinates(lastVisitOfDay.getLatitude(), lastVisitOfDay.getLongitude());
                if (matchedRouteId != null) {
                    log.debug("Resolved routeId {} from last visit of day coordinates ({}, {})",
                            matchedRouteId, lastVisitOfDay.getLatitude(), lastVisitOfDay.getLongitude());
                    return matchedRouteId;
                }
            }

        } catch (Exception e) {
            log.warn("Error resolving route ID via fallback logic: {}", e.getMessage(), e);
        }

        return null;
    }

    /**
     * Finds the last visit (by visit end time) for a user on a given date
     */
    private Visit findLastClosingVisitOfDay(Long userId, LocalDate date) {
        try {
            LocalDateTime startOfDay = date.atStartOfDay();
            LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();

            List<Visit> visitsOfDay = visitRepo.findByUserIdAndVisitStartBetweenAndDeletedFalse(userId, startOfDay, endOfDay);

            if (visitsOfDay.isEmpty()) {
                return null;
            }

            // Return the visit with the latest visitEnd time
            return visitsOfDay.stream()
                    .filter(v -> v.getVisitEnd() != null)
                    .max(Comparator.comparing(Visit::getVisitEnd))
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Error finding last visit of day: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Finds a route by matching the given coordinates against all routes' geofence (center + radius)
     * Uses Haversine distance formula
     */
    private Long findRouteByCoordinates(Double latitude, Double longitude) {
        try {
            List<Routes> allRoutes = routesRepo.findAllByDeletedFalse();
            for (Routes route : allRoutes) {
                if (route.getLatitude() != null && route.getLongitude() != null) {
                    double distanceKm = calculateHaversineDistance(
                            route.getLatitude().doubleValue(),
                            route.getLongitude().doubleValue(),
                            latitude,
                            longitude
                    );

                    // Check if coordinates fall within route's radius (with 1 km tolerance)
                    if (distanceKm <= (route.getRadiusInKm() + 1.0)) {
                        log.debug("Matched coordinates ({}, {}) to route {} at distance {} km",
                                latitude, longitude, route.getId(), distanceKm);
                        return route.getId();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Error finding route by coordinates: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Calculates distance between two geographic points using Haversine formula
     */
    private double calculateHaversineDistance(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0; // Earth's radius in kilometers
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c; // Distance in kilometers
    }

}
