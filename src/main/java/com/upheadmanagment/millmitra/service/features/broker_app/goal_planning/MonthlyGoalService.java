/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalProductBaseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalProductBaseResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoalProductBase;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.Unit;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalProductBaseRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.OrderRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.service.setting.MillService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * MonthlyGoalService - Service class for managing MonthlyGoal.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonthlyGoalService extends BrokerAppBaseService {

    private final MonthlyGoalProductBaseRepo monthlyGoalProductBaseRepo;
    private final MonthlyGoalRepo monthlyGoalRepo;
    private final MassagesUtil massagesUtil;
    private final MillService millService;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final MillRepo millRepo;
    private final OrderRepo orderRepo;
    // product targets are managed via MonthlyGoalProductBaseService/repo

    /**
     * getAllMonthlyGoals - Retrieves all monthly goals with pagination and optional filters.
     * For each sales executive, if monthly goal data exists, it maps the data;
     * otherwise, returns a response with null values but keeps monthOfYear and year.
     * Also includes previous month's target amount.
     *
     * @param page             The page number to retrieve (0-based).
     * @param size             The number of items per page.
     * @param salesExecutiveId Optional sales executive ID to filter.
     * @param monthOfYear      Optional month to filter.
     * @param year             Optional year to filter.
     * @param read             Optional boolean to filter empty goals.
     * @return CustomResponseWithPage containing the list of monthly goals and pagination details.
     */
    public CustomResponseWithPage<List<MonthlyGoalResponse>, Object> getAllMonthlyGoals(Integer page, Integer size, Long salesExecutiveId,
                                                                                        Integer monthOfYear, Integer year, Boolean read) throws AppException, InvalidArgumentException {
        CompletableFuture<List<ProductBagMapping>> productBagMappingsFuture = CompletableFuture.supplyAsync(productBagMappingRepo::findAllByDeletedFalse);
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        // Default to current month and year if not provided
        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        // Calculate previous month and year
        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        List<User> salesExecutives = new ArrayList<>();
        long totalElements;
        int totalPages;
        int pageNumber;

        // If salesExecutiveId is provided, fetch specific user (ignoring pagination for search, but applying it to response structure)
        if (Objects.nonNull(salesExecutiveId)) {
            User user = userRepo.findByIdAndDeletedFalse(salesExecutiveId).orElse(null);
            if (user != null) {
                // Check permissions
                boolean hasAccess = false;
                List<String> currentUserRoles = userAuthProvider.getUserDetails().getRoles();

                if (currentUserRoles.contains(Roles.ADMIN.name())) {
                    hasAccess = true;
                } else if (currentUserRoles.contains(Roles.SALE_HEAD.name())) {
                    // Check if Sale Head has matching mills with this user
                    List<Long> headMillIds = userAuthProvider.getUserDetails().getMills();
                    // We need to fetch mills for the target user to verify access
                    // Optimization: We fetch UserMills later anyway, but need it here for access check.
                    // Let's fetch strict here.
                    List<UserMill> targetUserMills = userMillRepo.findAllByUserIdInAndDeletedFalse(List.of(user.getId()));
                    if (targetUserMills.stream().anyMatch(um -> headMillIds.contains(um.getMillId()))) {
                        hasAccess = true;
                    }
                } else {
                    // Sale Manager can only see self
                    if (userAuthProvider.getUser().getId().equals(salesExecutiveId)) {
                        hasAccess = true;
                    }
                }

                if (hasAccess) {
                    salesExecutives.add(user);
                }
            }
            // For single result
            totalElements = salesExecutives.size();
            totalPages = salesExecutives.isEmpty() ? 0 : 1;
            pageNumber = 0;

        } else {
            // Get all sales executives based on user role with pagination
            Page<User> salesExecutivePage;
            if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
                salesExecutivePage = userRepo.findAllBaseOnRole(
                        Roles.SALE_MANAGER,
                        "",
                        pageable
                );
            } else if (userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
                salesExecutivePage = userRepo.findAllBaseOnRole(
                        Roles.SALE_MANAGER,
                        "",
                        userAuthProvider.getUserDetails().getMills(),
                        pageable
                );
            } else {
                salesExecutivePage = userRepo.findByIdInAndDeletedFalse(List.of(userAuthProvider.getUser().getId()), pageable);
            }
            salesExecutives = salesExecutivePage.getContent();
            totalElements = salesExecutivePage.getTotalElements();
            totalPages = salesExecutivePage.getTotalPages();
            pageNumber = salesExecutivePage.getNumber();
        }

        if (salesExecutives.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(0, 0L, 0),
                    null
            );
        }

        List<Long> salesExecutiveIds = salesExecutives.stream().map(User::getId).toList();

        // Start independent tasks concurrently
        CompletableFuture<Map<Long, List<MillDTO>>> userMillsMapFuture = CompletableFuture.supplyAsync(() -> {
            List<UserMill> allUserMills = userMillRepo.findAllByUserIdInAndDeletedFalse(salesExecutiveIds);
            Set<Long> allMillIds = allUserMills.stream().map(UserMill::getMillId).collect(Collectors.toSet());
            List<Mill> allMills = millRepo.findAllById(allMillIds);
            Map<Long, MillDTO> millMap = allMills.stream()
                    .collect(Collectors.toMap(Mill::getId, millService::mapFromMillEntity));

            return allUserMills.stream()
                    .collect(Collectors.groupingBy(
                            UserMill::getUserId,
                            Collectors.mapping(um -> millMap.get(um.getMillId()), Collectors.toList())
                    ));
        });

        CompletableFuture<List<MonthlyGoal>> currentMonthGoalsFuture = CompletableFuture.supplyAsync(() ->
                monthlyGoalRepo.findAllBySalesExecutiveIdInAndMonthOfYearAndYearAndDeletedFalse(salesExecutiveIds, targetMonth, targetYear)
        );

        CompletableFuture<List<MonthlyGoal>> previousMonthGoalsFuture = CompletableFuture.supplyAsync(() ->
                monthlyGoalRepo.findAllBySalesExecutiveIdInAndMonthOfYearAndYearAndDeletedFalse(salesExecutiveIds, previousMonth, previousYear)
        );

        CompletableFuture<List<com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO>> orderAggregationsFuture = CompletableFuture.supplyAsync(() -> {
            LocalDateTime startDateTime = LocalDate.of(targetYear, targetMonth, 1).atStartOfDay();
            LocalDateTime endDateTime = startDateTime.plusMonths(1).minusNanos(1);
            return orderRepo.findOrderAggregations(salesExecutiveIds, startDateTime, endDateTime);
        });

        // Wait for all futures to complete
        CompletableFuture.allOf(
                productBagMappingsFuture,
                userMillsMapFuture,
                currentMonthGoalsFuture,
                previousMonthGoalsFuture,
                orderAggregationsFuture
        ).join();

        // Retrieve results from futures
        Map<Long, List<MillDTO>> userMillsMap;
        List<MonthlyGoal> currentMonthGoals;
        List<MonthlyGoal> previousMonthGoals;
        List<ProductBagMapping> productBagMappings;
        List<com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO> orderAggregations;

        try {
            userMillsMap = userMillsMapFuture.get();
            currentMonthGoals = currentMonthGoalsFuture.get();
            previousMonthGoals = previousMonthGoalsFuture.get();
            productBagMappings = Objects.requireNonNullElse(productBagMappingsFuture.get(), new ArrayList<>());
            orderAggregations = Objects.requireNonNullElse(orderAggregationsFuture.get(), new ArrayList<>());
        } catch (Exception e) {
            log.error("Error retrieving futures result", e);
            throw new RuntimeException("Error processing request");
        }

        Set<Long> monthlyGoalIds = new HashSet<>();
        // Create a map for quick lookup of current month goals by salesExecutiveId
        Map<Long, MonthlyGoal> currentGoalsMap = currentMonthGoals.stream().peek(
                mg -> monthlyGoalIds.add(mg.getId())
        ).collect(Collectors.toMap(MonthlyGoal::getSalesExecutiveId, Function.identity(), (a, b) -> a));

        // Create a map for quick lookup of previous month goals by salesExecutiveId
        Map<Long, MonthlyGoal> previousGoalsMap = previousMonthGoals.stream().peek(
                mg -> monthlyGoalIds.add(mg.getId())
        ).collect(Collectors.toMap(MonthlyGoal::getSalesExecutiveId, Function.identity(), (a, b) -> a));

        Map<Long, List<MonthlyGoalProductBase>> productBaseDetailsMap = getAllProductBaseDetails(
                monthlyGoalIds
        );

        // Map<ProductBagMappingId, BagWeight>
        Map<Long, BigDecimal> productBagWeightMap = new HashMap<>();
        for (ProductBagMapping pbm : productBagMappings) {
            // Assuming bagWeight is double in Entity, convert to BigDecimal
            productBagWeightMap.put(pbm.getId(), BigDecimal.valueOf(pbm.getBagWeight()));
        }

        // Map<SalesExecutiveId, Map<ProductBagMappingId, AchievedQuantityPair>>
        Map<Long, Map<Long, AchievedQuantityPair>> achievedMap = new HashMap<>();

        for (com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO aggregation : orderAggregations) {
            Long executiveId = aggregation.getSalesExecutiveId();
            Long productId = aggregation.getProductBagMappingId();
            Long totalQuantity = aggregation.getTotalQuantity();

            if (executiveId == null || productId == null || totalQuantity == null) continue;

            BigDecimal quantity = BigDecimal.valueOf(totalQuantity);
            BigDecimal bagWeight = productBagWeightMap.getOrDefault(productId, BigDecimal.ZERO);
            // Calculate weight in Quintals using aggregated quantity
            // WeightInKg = quantity * bagWeight
            // WeightInQuintal = WeightInKg / 100
            BigDecimal weightInQuintal = quantity.multiply(bagWeight).divide(BigDecimal.valueOf(100), RoundingMode.HALF_UP);

            achievedMap.computeIfAbsent(executiveId, k -> new HashMap<>())
                    .compute(productId, (k, v) -> {
                        if (v == null) v = new AchievedQuantityPair();
                        v.add(quantity, weightInQuintal);
                        return v;
                    });
        }

        // Build response for each sales executive
        List<ProductBagMapping> finalProductBagMappings = productBagMappings;
        List<MonthlyGoalResponse> responses = salesExecutives.stream()
                .map(salesExecutive -> {
                    List<MillDTO> mills = userMillsMap.getOrDefault(salesExecutive.getId(), List.of());
                    return buildMonthlyGoalResponse(salesExecutive, currentGoalsMap, previousGoalsMap,
                            targetMonth, targetYear, productBaseDetailsMap, finalProductBagMappings, mills,
                            achievedMap.getOrDefault(salesExecutive.getId(), Map.of()));
                })
                .peek(response -> {
                    if (Boolean.TRUE.equals(read)) {
                        List<MonthlyGoalProductBaseResponse> filteredDetails = response.getProductWiseDetails().stream()
                                .filter(detail -> detail.getTargetAmount() != null)
                                .toList();
                        response.setProductWiseDetails(filteredDetails);
                    }
                })
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(pageNumber, totalElements, totalPages),
                null
        );
    }

    /**
     * getAllMonthlyGoalsByProduct - Retrieves all monthly goals with pagination and optional filters based on productBagMapping.
     * For each productBagMapping, if monthly goal data exists, it maps the data;
     * otherwise, returns a response with null values but keeps monthOfYear and year.
     * Also includes previous month's target amount.
     *
     * @param page                The page number to retrieve (0-based).
     * @param size                The number of items per page.
     * @param productBagMappingId Optional productBagMapping ID to filter.
     * @param monthOfYear         Optional month to filter.
     * @param year                Optional year to filter.
     * @return CustomResponseWithPage containing the list of monthly goals with product-wise details and pagination.
     */
    public CustomResponseWithPage<List<MonthlyGoalProductBaseResponse>, Object> getAllMonthlyGoalsByProduct(Integer page, Integer size, Long productBagMappingId,
                                                                                                            Integer monthOfYear, Integer year) {
        // Default to current month and year if not provided
        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        // Calculate previous month and year
        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        // Get all product bag mappings
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();

        // Filter by productBagMappingId if provided
        if (Objects.nonNull(productBagMappingId)) {
            productBagMappings = productBagMappings.stream()
                    .filter(pbm -> pbm.getId().equals(productBagMappingId))
                    .toList();
        }

        // Apply pagination manually
        int totalElements = productBagMappings.size();
        int totalPages = 0;
        int currentPage = 0;

        if (Objects.nonNull(page) && Objects.nonNull(size) && size > 0) {
            totalPages = (int) Math.ceil((double) totalElements / size);
            currentPage = page;
            int fromIndex = page * size;
            int toIndex = Math.min(fromIndex + size, totalElements);
            if (fromIndex < totalElements) {
                productBagMappings = productBagMappings.subList(fromIndex, toIndex);
            } else {
                productBagMappings = new ArrayList<>();
            }
        }

        if (productBagMappings.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(currentPage, totalElements, totalPages),
                    null
            );
        }

        // Get all product base details for these monthly goals (Grouped by ProductBagMappingId for product-wise view)
        List<MonthlyGoalProductBase> currentMonthBaseList = monthlyGoalProductBaseRepo.findByMonthBases(
                targetMonth,
                targetYear,
                productBagMappingId,
                Pageable.unpaged()
        ).getContent(); // Ensure we get list

        Map<Long, List<MonthlyGoalProductBase>> currentMonthData = currentMonthBaseList.stream()
                .collect(Collectors.groupingBy(MonthlyGoalProductBase::getProductBagMappingId));

        Map<Long, List<MonthlyGoalProductBase>> previousMonthData = monthlyGoalProductBaseRepo.findByMonthBases(
                previousMonth,
                previousYear,
                productBagMappingId,
                Pageable.unpaged()
        ).stream().collect(Collectors.groupingBy(MonthlyGoalProductBase::getProductBagMappingId));

        // Calculate Achieved Goals
        // 1. Identify relevant Sales Executives from the Goals
        Set<Long> monthlyGoalIds = currentMonthBaseList.stream()
                .map(MonthlyGoalProductBase::getMonthlyGoalId)
                .collect(Collectors.toSet());

        Set<Long> salesExecutiveIds = new HashSet<>();
        if (!monthlyGoalIds.isEmpty()) {
            List<MonthlyGoal> goals = monthlyGoalRepo.findAllById(monthlyGoalIds);
            salesExecutiveIds = goals.stream().map(MonthlyGoal::getSalesExecutiveId).collect(Collectors.toSet());
        }

        // 2. Fetch Aggregated Orders for these Executives
        Map<Long, AchievedQuantityPair> achievedProductMap = new HashMap<>(); // Map<ProductBagMappingId, Pair>

        if (!salesExecutiveIds.isEmpty()) {
            LocalDateTime startDateTime = LocalDate.of(targetYear, targetMonth, 1).atStartOfDay();
            LocalDateTime endDateTime = startDateTime.plusMonths(1).minusNanos(1);

            // Need bag weights
            Map<Long, BigDecimal> productBagWeightMap = productBagMappings.stream()
                    .collect(Collectors.toMap(ProductBagMapping::getId, pbm -> BigDecimal.valueOf(pbm.getBagWeight())));

            List<com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO> aggregations =
                    orderRepo.findOrderAggregations(new ArrayList<>(salesExecutiveIds), startDateTime, endDateTime);

            for (com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO agg : aggregations) {
                Long pid = agg.getProductBagMappingId();
                if (pid == null) continue;

                BigDecimal quantity = BigDecimal.valueOf(agg.getTotalQuantity());
                BigDecimal bagWeight = productBagWeightMap.getOrDefault(pid, BigDecimal.ZERO);
                BigDecimal weightInQuintal = quantity.multiply(bagWeight).divide(BigDecimal.valueOf(100), RoundingMode.HALF_UP);

                achievedProductMap.computeIfAbsent(pid, k -> new AchievedQuantityPair())
                        .add(quantity, weightInQuintal);
            }
        }

        // Build response for each product bag mapping
        List<MonthlyGoalProductBaseResponse> responses = productBagMappings.stream()
                .map(productBagMapping -> buildProductWiseResponse(
                        productBagMapping,
                        currentMonthData.getOrDefault(productBagMapping.getId(), List.of()),
                        previousMonthData.getOrDefault(productBagMapping.getId(), List.of()),
                        achievedProductMap.getOrDefault(productBagMapping.getId(), new AchievedQuantityPair())
                ))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(currentPage, totalElements, totalPages),
                null
        );
    }


    /**
     * buildProductWiseResponse - Builds a MonthlyGoalProductBaseResponse for a productBagMapping with aggregated data.
     *
     * @param productBagMapping       The product bag mapping entity.
     * @param currentProductBaseList  List of current month's product base details for this product.
     * @param previousProductBaseList List of previous month's product base details for this product.
     * @param achievedQuantityPair    Achieved quantity details to calculate and include achieved goals.
     * @return MonthlyGoalProductBaseResponse containing the aggregated product goal details.
     */
    private MonthlyGoalProductBaseResponse buildProductWiseResponse(
            ProductBagMapping productBagMapping,
            List<MonthlyGoalProductBase> currentProductBaseList,
            List<MonthlyGoalProductBase> previousProductBaseList,
            AchievedQuantityPair achievedQuantityPair
    ) {
        // Calculate total target amount for current month (sum of all sales executives' targets for this product)
        java.math.BigDecimal currentTotalTarget = currentProductBaseList.stream()
                .map(MonthlyGoalProductBase::getTargetAmount)
                .filter(Objects::nonNull)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        // Calculate total target amount for previous month
        java.math.BigDecimal previousTotalTarget = previousProductBaseList.stream()
                .map(MonthlyGoalProductBase::getTargetAmount)
                .filter(Objects::nonNull)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        BigDecimal achieved;
        // Determine unit from first available goal or default.
        // Assuming unit is consistent across goals for the same product.
        Unit unit = currentProductBaseList.stream()
                .map(MonthlyGoalProductBase::getUnit)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(Unit.BAG); // Default to BAG if no goal set

        if (unit == Unit.TON) {
            achieved = achievedQuantityPair.weight.divide(BigDecimal.TEN, RoundingMode.HALF_UP);
        } else {
            achieved = achievedQuantityPair.bags;
        }

        return MonthlyGoalProductBaseResponse.builder()
                .monthlyGoalId(null) // Aggregated data, no single monthly goal id
                .productBagMapping(mapFromProductBagMappingLite(productBagMapping))
                .targetAmount(currentTotalTarget.compareTo(java.math.BigDecimal.ZERO) == 0 ? null : currentTotalTarget)
                .previousMonthTargetAmount(previousTotalTarget.compareTo(java.math.BigDecimal.ZERO) == 0 ? null : previousTotalTarget)
                .achievedGoal(achieved.compareTo(BigDecimal.ZERO) == 0 ? null : achieved)
                .build();
    }

    /**
     * buildMonthlyGoalResponse - Builds a MonthlyGoalResponse for a sales executive.
     *
     * @param salesExecutive   The sales executive user.
     * @param currentGoalsMap  Map of current month goals by salesExecutiveId.
     * @param previousGoalsMap Map of previous month goals by salesExecutiveId.
     * @param monthOfYear      The target month.
     * @param year             The target year.
     * @return MonthlyGoalResponse containing the goal details.
     */
    private MonthlyGoalResponse buildMonthlyGoalResponse(User salesExecutive, Map<Long, MonthlyGoal> currentGoalsMap, Map<Long, MonthlyGoal> previousGoalsMap,
                                                         int monthOfYear, int year, Map<Long, List<MonthlyGoalProductBase>> productBaseDetailsMap, List<ProductBagMapping> productBagMappings,
                                                         List<MillDTO> mills, Map<Long, AchievedQuantityPair> achievedProductMap) {
        MonthlyGoal currentGoal = currentGoalsMap.get(salesExecutive.getId());
        MonthlyGoal previousGoal = previousGoalsMap.get(salesExecutive.getId());
        List<MonthlyGoalProductBase> currentProductBaseDetails = currentGoal != null ? productBaseDetailsMap.getOrDefault(currentGoal.getId(), List.of()) : List.of();
        List<MonthlyGoalProductBase> previousProductBaseDetails = previousGoal != null ? productBaseDetailsMap.getOrDefault(previousGoal.getId(), List.of()) : List.of();

        // Map sales executive to UserDTO
        UserDTO salesExecutiveDTO = modelMapper.map(salesExecutive, UserDTO.class);
        salesExecutiveDTO.setMill(mills);
        salesExecutiveDTO.setRole(collectRoleBase(salesExecutive));

        List<MonthlyGoalProductBaseResponse> productWiseDetails = productBagMappings.stream()
                .map(productBagMapping -> buildMonthlyGoalProductBaseResponse(
                        productBagMapping,
                        currentProductBaseDetails.stream().collect(Collectors.toMap(
                                MonthlyGoalProductBase::getProductBagMappingId,
                                Function.identity(),
                                (a, b) -> a
                        )),
                        previousProductBaseDetails.stream().collect(Collectors.toMap(
                                MonthlyGoalProductBase::getProductBagMappingId,
                                Function.identity(),
                                (a, b) -> a
                        )),
                        achievedProductMap.getOrDefault(productBagMapping.getId(), new AchievedQuantityPair())
                ))
                .toList();

        if (currentGoal != null) {
            MonthlyGoalResponse response = mapToDTO(currentGoal);
            response.setSalesExecutive(salesExecutiveDTO);
            response.setProductWiseDetails(productWiseDetails);
            return response;
        } else {
            return MonthlyGoalResponse.builder()
                    .salesExecutive(salesExecutiveDTO)
                    .party(null)
                    .productWiseDetails(productWiseDetails)
                    .monthOfYear(monthOfYear)
                    .year(year)
                    .build();
        }
    }

    /**
     * buildMonthlyGoalProductBaseResponse - Builds a MonthlyGoalProductBaseResponse for a productBagMapping.
     *
     * @param productBagMapping    contains the product bag mapping details.
     * @param currentGoalsMap      contains the current month's goals mapped by productBagMappingId.
     * @param previousGoalsMap     contains the previous month's goals mapped by productBagMappingId.
     * @param achievedQuantityPair contains the aggregated achieved quantities (bag and weight).
     * @return MonthlyGoalProductBaseResponse containing the product goal details.
     * @implNote This method builds the response for a specific ProductBagMapping by checking
     * the current and previous goals maps for target amounts.
     * @author SUNIT MAL
     * @since 30-12-25
     */
    private MonthlyGoalProductBaseResponse buildMonthlyGoalProductBaseResponse(
            ProductBagMapping productBagMapping,
            Map<Long, MonthlyGoalProductBase> currentGoalsMap,
            Map<Long, MonthlyGoalProductBase> previousGoalsMap,
            AchievedQuantityPair achievedQuantityPair
    ) {

        MonthlyGoalProductBase currentGoal =
                currentGoalsMap.get(productBagMapping.getId());
        MonthlyGoalProductBase previousGoal =
                previousGoalsMap.get(productBagMapping.getId());

        BigDecimal achieved;
        if (currentGoal != null && currentGoal.getUnit() == Unit.TON) {
            achieved = achievedQuantityPair.weight.divide(BigDecimal.TEN, RoundingMode.HALF_UP);
        } else {
            // Default to BAG if not specified or specified as BAG
            // Or if goal is missing, default to BAG? Or usually BAG is default.
            achieved = achievedQuantityPair.bags;
        }

        if (currentGoal != null) {
            MonthlyGoalProductBaseResponse response = mapToDTO(currentGoal);
            response.setProductBagMapping(mapFromProductBagMappingLite(productBagMapping));
            response.setPreviousMonthTargetAmount(
                    previousGoal != null ? previousGoal.getTargetAmount() : null
            );
            response.setAchievedGoal(achieved.compareTo(BigDecimal.ZERO) == 0 ? null : achieved);
            return response;
        }

        return MonthlyGoalProductBaseResponse.builder()
                .monthlyGoalId(null)
                .productBagMapping(mapFromProductBagMappingLite(productBagMapping))
                .targetAmount(null)
                .productBagMappingId(productBagMapping.getId())
                .previousMonthTargetAmount(
                        previousGoal != null ? previousGoal.getTargetAmount() : null
                )
                .achievedGoal(achieved.compareTo(BigDecimal.ZERO) == 0 ? null : achieved)
                .build();
    }

    /**
     * createMonthlyGoal - Creates a new monthly goal.
     *
     * @param request The MonthlyGoalRequest containing goal details.
     * @return MonthlyGoalResponse containing the created goal details.
     */
    @Transactional
    public MonthlyGoalResponse createMonthlyGoal(MonthlyGoalRequest request) {
        if (monthlyGoalRepo.existsBySalesExecutiveIdAndMonthOfYearAndYearAndDeletedFalse(
                request.getSalesExecutiveId(),
                request.getMonthOfYear(),
                request.getYear()
        )) {
            log.warn("Sales executive {} already has a target for month {} year {}. Skipping creation.",
                    request.getSalesExecutiveId(), request.getMonthOfYear(), request.getYear());
            return null;
        }

        MonthlyGoal monthlyGoal = modelMapper.map(request, MonthlyGoal.class);
        monthlyGoal.setDeleted(false);
        monthlyGoal = monthlyGoalRepo.save(monthlyGoal);
        createMonthlyGoalProductBase(request.getProductWiseDetails(), monthlyGoal.getId());
        return mapToDTO(monthlyGoal);
    }

    /**
     * updateMonthlyGoal - Batch updates monthly goals.
     * If id is null, creates a new entry (only one target per sales executive per month).
     * If id is provided, updates the existing entry.
     * If any error occurs during batch processing, skip that item and continue with the rest.
     *
     * @param requests List of MonthlyGoalRequest containing goal details.
     * @return List of MonthlyGoalResponse containing the processed goal details (successful ones only).
     */
    @Transactional
    public List<MonthlyGoalResponse> updateMonthlyGoal(List<MonthlyGoalRequest> requests) {
        List<MonthlyGoalResponse> responses = new ArrayList<>();

        for (MonthlyGoalRequest request : requests) {
            try {
                MonthlyGoalResponse response;
                if (request.getId() == null || request.getId() == -1) {
                    response = createMonthlyGoal(request);
                } else
                    response = processMonthlyGoalRequest(request);

                if (response != null) {
                    responses.add(response);
                }
            } catch (Exception e) {
                // Log the error and skip this request
                log.warn("Error processing monthly goal request for salesExecutiveId: {}, monthOfYear: {}, year: {}. Error: {}",
                        request.getSalesExecutiveId(), request.getMonthOfYear(), request.getYear(), e.getMessage());
                // Continue with next request - don't revert
            }
        }

        return responses;
    }

    /**
     * processMonthlyGoalRequest - Processes a single monthly goal request.
     * If id is null, creates a new entry (checks for duplicate first).
     * If id is provided, updates the existing entry.
     *
     * @param request The MonthlyGoalRequest to process.
     * @return MonthlyGoalResponse containing the processed goal details.
     */

    private MonthlyGoalResponse processMonthlyGoalRequest(MonthlyGoalRequest request) {
        MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(request.getId())
                .orElse(null);
        if (monthlyGoal == null) {
            return null;
        }
        updateMonthlyGoalProductBase(request.getProductWiseDetails(), monthlyGoal.getId());
        return mapToDTO(monthlyGoal);

    }

    /**
     * deleteMonthlyGoal - Soft deletes a monthly goal by ID.
     *
     * @param id The ID of the monthly goal to delete.
     * @return MonthlyGoalResponse containing the deleted goal details.
     * @throws AppException If the monthly goal is not found.
     */
    @Transactional
    public MonthlyGoalResponse deleteMonthlyGoal(Long id) throws AppException {
        MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("MonthlyGoal with id {} not found when performing delete", id);
                    return new AppException(massagesUtil.languageProcess("global.monthlyGoal.notFound", null));
                });

        monthlyGoal.setDeleted(true);
        monthlyGoal = monthlyGoalRepo.save(monthlyGoal);
        deleteMonthlyGoalBaseOnParent(monthlyGoal.getId());
        return mapToDTO(monthlyGoal);
    }

    /**
     * getMonthlyGoalById - Retrieves a monthly goal by ID.
     *
     * @param id The ID of the monthly goal to retrieve.
     * @return MonthlyGoalResponse containing the goal details.
     * @throws AppException If the monthly goal is not found.
     */
    public MonthlyGoalResponse getMonthlyGoalById(Long id) throws AppException {
        MonthlyGoal monthlyGoal = monthlyGoalRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    log.error("MonthlyGoal with id {} not found", id);
                    return new AppException(massagesUtil.languageProcess("global.monthlyGoal.notFound", null));
                });
        CompletableFuture<List<ProductBagMapping>> productBagMappingsFuture = CompletableFuture.supplyAsync(productBagMappingRepo::findAllByDeletedFalse);
        MonthlyGoal previousMonthGoal = monthlyGoalRepo.findBySalesExecutiveIdAndMonthOfYearAndYearAndDeletedFalse(
                monthlyGoal.getSalesExecutiveId(),
                monthlyGoal.getMonthOfYear() == 1 ? 12 : monthlyGoal.getMonthOfYear() - 1,
                monthlyGoal.getMonthOfYear() == 1 ? monthlyGoal.getYear() - 1 : monthlyGoal.getYear()
        ).orElse(null);


        Map<Long, List<MonthlyGoalProductBase>> productWiseDetails = getAllProductBaseDetails(
                List.of(monthlyGoal.getId(), previousMonthGoal != null ? previousMonthGoal.getId() : -1L)
        );
        MonthlyGoalResponse response = mapToDTO(monthlyGoal);
        List<ProductBagMapping> productBagMappings = new ArrayList<>();
        try {
            productBagMappings = productBagMappingsFuture.join();
        } catch (Exception e) {
            log.error("Error fetching product bag mappings", e);
        }
        response.setProductWiseDetails(
                productBagMappings.stream().map(
                        productBagMapping -> buildMonthlyGoalProductBaseResponse(
                                productBagMapping,
                                productWiseDetails.getOrDefault(monthlyGoal.getId(), List.of()).stream().collect(Collectors.toMap(
                                        MonthlyGoalProductBase::getProductBagMappingId,
                                        Function.identity(),
                                        (a, b) -> a
                                )),
                                previousMonthGoal != null ? productWiseDetails.getOrDefault(previousMonthGoal.getId(), List.of()).stream().collect(Collectors.toMap(
                                        MonthlyGoalProductBase::getProductBagMappingId,
                                        Function.identity(),
                                        (a, b) -> a
                                )) : Map.of(),
                                new AchievedQuantityPair()
                        )
                ).toList()
        );
        return response;
    }

    /**
     * getAllMonthlyGoalsByParty - Retrieves all monthly goals with pagination and optional filters based on party.
     * For each party, if monthly goal data exists, it maps the data;
     * otherwise, returns a response with null values but keeps monthOfYear and year.
     * Also includes previous month's target amount.
     *
     * @param page        The page number to retrieve (0-based).
     * @param size        The number of items per page.
     * @param partyId     Optional party ID to filter.
     * @param monthOfYear Optional month to filter.
     * @param year        Optional year to filter.
     * @return CustomResponseWithPage containing the list of monthly goals and pagination details.
     */
    public CustomResponseWithPage<List<MonthlyGoalResponse>, Object> getAllMonthlyGoalsByParty(Integer page, Integer size, Long partyId,
                                                                                               Integer monthOfYear, Integer year) {
        CompletableFuture<List<ProductBagMapping>> productBagMappingsFuture = CompletableFuture.supplyAsync(productBagMappingRepo::findAllByDeletedFalse);
        // Default to current month and year if not provided
        LocalDate now = LocalDate.now();
        int targetMonth = Objects.nonNull(monthOfYear) ? monthOfYear : now.getMonthValue();
        int targetYear = Objects.nonNull(year) ? year : now.getYear();

        // Calculate previous month and year
        int previousMonth = targetMonth == 1 ? 12 : targetMonth - 1;
        int previousYear = targetMonth == 1 ? targetYear - 1 : targetYear;

        Pageable pageRequest = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();

        // Get customers (parties) - Optimized with pagination
        Page<Customer> partyPage;
        if (Objects.nonNull(partyId)) {
            Customer party = customerRepo.findByIdAndDeletedFalse(partyId)
                    .filter(c -> c.isSalesSupplier() && !c.isBlock())
                    .orElse(null);
            partyPage = party != null ? new PageImpl<>(List.of(party)) : Page.empty();
        } else {
            partyPage = customerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse(pageRequest);
        }

        List<Customer> parties = partyPage.getContent();

        if (parties.isEmpty()) {
            return new CustomResponseWithPage<>(
                    new ArrayList<>(),
                    new Pagination(Objects.nonNull(page) ? page : 0, partyPage.getTotalElements(), partyPage.getTotalPages()),
                    null
            );
        }

        List<Long> partyIds = parties.stream()
                .map(Customer::getId)
                .toList();

        // Fetch current month goals for these parties
        List<MonthlyGoal> currentMonthGoals = monthlyGoalRepo
                .findAllByPartyIdInAndMonthOfYearAndYearAndDeletedFalse(partyIds, targetMonth, targetYear);

        // Fetch previous month goals for these parties
        List<MonthlyGoal> previousMonthGoals = monthlyGoalRepo
                .findAllByPartyIdInAndMonthOfYearAndYearAndDeletedFalse(partyIds, previousMonth, previousYear);

        Set<Long> monthlyGoalIds = new HashSet<>();
        // Create a map for quick lookup of current month goals by partyId
        Map<Long, MonthlyGoal> currentGoalsMap = currentMonthGoals.stream().peek(
                mg -> monthlyGoalIds.add(mg.getId())
        ).collect(Collectors.toMap(MonthlyGoal::getPartyId, Function.identity(), (a, b) -> a));

        // Create a map for quick lookup of previous month goals by partyId
        Map<Long, MonthlyGoal> previousGoalsMap = previousMonthGoals.stream().peek(
                mg -> monthlyGoalIds.add(mg.getId())
        ).collect(Collectors.toMap(MonthlyGoal::getPartyId, Function.identity(), (a, b) -> a));

        Map<Long, List<MonthlyGoalProductBase>> productBaseDetailsMap = getAllProductBaseDetails(
                monthlyGoalIds
        );
        List<ProductBagMapping> productBagMappings = new ArrayList<>();
        try {
            productBagMappings = productBagMappingsFuture.join();
        } catch (Exception e) {
            log.error("Error fetching product bag mappings", e);
        }

        // Build response for each party
        List<ProductBagMapping> finalProductBagMappings = productBagMappings;
        List<MonthlyGoalResponse> responses = parties.stream()
                .map(party -> buildMonthlyGoalResponseByParty(party, currentGoalsMap, previousGoalsMap, targetMonth, targetYear, productBaseDetailsMap, finalProductBagMappings))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(partyPage.getNumber(), partyPage.getTotalElements(), partyPage.getTotalPages()),
                null
        );
    }

    /**
     * buildMonthlyGoalResponseByParty - Builds a MonthlyGoalResponse for a party.
     *
     * @param party                 The party entity.
     * @param currentGoalsMap       Map of current month goals by partyId.
     * @param previousGoalsMap      Map of previous month goals by partyId.
     * @param monthOfYear           The target month.
     * @param year                  The target year.
     * @param productBaseDetailsMap Map of product base details by monthlyGoalId.
     * @param productBagMappings    List of all product bag mappings.
     * @return MonthlyGoalResponse containing the goal details.
     */
    private MonthlyGoalResponse buildMonthlyGoalResponseByParty(
            Customer party,
            Map<Long, MonthlyGoal> currentGoalsMap,
            Map<Long, MonthlyGoal> previousGoalsMap,
            int monthOfYear, int year,
            Map<Long, List<MonthlyGoalProductBase>> productBaseDetailsMap,
            List<ProductBagMapping> productBagMappings) {

        MonthlyGoal currentGoal = currentGoalsMap.get(party.getId());
        MonthlyGoal previousGoal = previousGoalsMap.get(party.getId());
        List<MonthlyGoalProductBase> currentProductBaseDetails = currentGoal != null ? productBaseDetailsMap.getOrDefault(currentGoal.getId(), List.of()) : List.of();
        List<MonthlyGoalProductBase> previousProductBaseDetails = previousGoal != null ? productBaseDetailsMap.getOrDefault(previousGoal.getId(), List.of()) : List.of();

        List<MonthlyGoalProductBaseResponse> productWiseDetails = productBagMappings.stream()
                .map(productBagMapping -> buildMonthlyGoalProductBaseResponse(
                        productBagMapping,
                        currentProductBaseDetails.stream().collect(Collectors.toMap(
                                MonthlyGoalProductBase::getProductBagMappingId,
                                Function.identity(),
                                (a, b) -> a
                        )),
                        previousProductBaseDetails.stream().collect(Collectors.toMap(
                                MonthlyGoalProductBase::getProductBagMappingId,
                                Function.identity(),
                                (a, b) -> a
                        )),
                        new AchievedQuantityPair()
                ))
                .toList();

        if (currentGoal != null) {
            MonthlyGoalResponse response = mapToDTO(currentGoal);
            response.setParty(mapFromCustomerEntityForSales(party));
            response.setProductWiseDetails(productWiseDetails);
            return response;
        } else {
            return MonthlyGoalResponse.builder()
                    .salesExecutive(null)
                    .party(mapFromCustomerEntityForSales(party))
                    .monthOfYear(monthOfYear)
                    .year(year)
                    .productWiseDetails(productWiseDetails)
                    .build();
        }
    }

    /**
     * Retrieves all monthly goal products grouped by product.
     */
    private Map<Long, List<MonthlyGoalProductBase>> getAllProductBaseDetails(
            Collection<Long> monthlyGoalIds
    ) {
        List<MonthlyGoalProductBase> currentMonthProductGoals = monthlyGoalProductBaseRepo.findAllByMonthlyGoalIdInAndDeletedFalse(monthlyGoalIds);

        return currentMonthProductGoals.stream().collect(Collectors.groupingBy(MonthlyGoalProductBase::getMonthlyGoalId));
    }

    private void createMonthlyGoalProductBase(
            List<MonthlyGoalProductBaseRequest> request, Long monthlyGoalId
    ) {
        List<MonthlyGoalProductBase> entities = new ArrayList<>();
        for (MonthlyGoalProductBaseRequest monthlyGoalProductBaseRequest : request) {
            if (monthlyGoalProductBaseRepo.existsByMonthlyGoalIdAndProductBagMappingIdAndDeletedFalse(monthlyGoalId, monthlyGoalProductBaseRequest.getProductBagMappingId())) {
                log.warn("MonthlyGoalProductBase already exists for monthlyGoalId={} and productBagMappingId={}. Skipping creation.",
                        monthlyGoalId, monthlyGoalProductBaseRequest.getProductBagMappingId());
                continue;
            }
            entities.add(
                    MonthlyGoalProductBase.builder()
                            .monthlyGoalId(monthlyGoalId)
                            .productBagMappingId(monthlyGoalProductBaseRequest.getProductBagMappingId())
                            .targetAmount(monthlyGoalProductBaseRequest.getTargetAmount())
                            .unit(monthlyGoalProductBaseRequest.getUnit())
                            .build()
            );
        }
        monthlyGoalProductBaseRepo.saveAll(entities);
    }

    private void updateMonthlyGoalProductBase(
            List<MonthlyGoalProductBaseRequest> requests, Long monthlyGoalId
    ) {
        for (MonthlyGoalProductBaseRequest request : requests) {
            try {
                processMonthlyGoalProductBaseRequest(request, monthlyGoalId);
            } catch (Exception e) {
                log.warn(
                        "Error processing monthlyGoalId={}, productBagMappingId={}",
                        request.getMonthlyGoalId(),
                        request.getProductBagMappingId(),
                        e
                );
            }
        }
    }

    private void processMonthlyGoalProductBaseRequest(
            MonthlyGoalProductBaseRequest request, Long monthlyGoalId
    ) {
        if (request.getId() == null) {
            createMonthlyGoalProductBase(List.of(request), monthlyGoalId);
        }

        MonthlyGoalProductBase entity = monthlyGoalProductBaseRepo.findByIdAndDeletedFalse(request.getId()).orElse(null);
        if (entity == null) {
            log.warn("MonthlyGoalProductBase with id {} not found. Skipping update.", request.getId());
            return;
        }
        PartialUpdateUtil.updateIfNotNull(request.getTargetAmount(), entity::setTargetAmount);
        PartialUpdateUtil.updateIfNotNull(request.getUnit(), entity::setUnit);
        mapToDTO(monthlyGoalProductBaseRepo.save(entity));
    }

    public MonthlyGoalProductBaseResponse deleteMonthlyGoalProductBase(Long id)
            throws AppException {

        MonthlyGoalProductBase entity =
                monthlyGoalProductBaseRepo.findByIdAndDeletedFalse(id)
                        .orElseThrow(() -> new AppException(
                                massagesUtil.languageProcess(
                                        "global.monthlyGoalProductBase.notFound",
                                        null
                                )
                        ));

        entity.setDeleted(true);
        return mapToDTO(monthlyGoalProductBaseRepo.save(entity));
    }

    public void deleteMonthlyGoalBaseOnParent(Long id) {

        List<MonthlyGoalProductBase> entitys = monthlyGoalProductBaseRepo.findAllByMonthlyGoalIdAndDeletedFalse(id).stream().peek(
                mgb -> mgb.setDeleted(true)
        ).toList();

        monthlyGoalProductBaseRepo.saveAll(entitys);
    }

    @lombok.Data
    private static class AchievedQuantityPair {
        BigDecimal bags = BigDecimal.ZERO;
        BigDecimal weight = BigDecimal.ZERO;

        void add(BigDecimal b, BigDecimal w) {
            if (b != null) bags = bags.add(b);
            if (w != null) weight = weight.add(w);
        }
    }

}
