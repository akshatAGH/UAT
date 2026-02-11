/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.dashboard;

import com.upheadmanagment.millmitra.dto.features.broker_app.response.dashboard.BrokerDashboardResponse;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.contactmanagement.CustomerSalesManager;
import com.upheadmanagment.millmitra.entity.features.broker_app.contactmanagement.Retailer;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoalProductBase;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.OrderStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerSalesManagerRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalProductBaseRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.MonthlyGoalRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.OrderRepo;
import com.upheadmanagment.millmitra.repository.features.contactmanagement.RetailerRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BrokerDashboardService extends BrokerAppBaseService {

    private final OrderRepo orderRepo;
    private final MonthlyGoalRepo monthlyGoalRepo;
    private final MonthlyGoalProductBaseRepo monthlyGoalProductBaseRepo;
    private final RetailerRepo retailerRepo;
    private final CustomerRepo customerRepo;
    private final CustomerSalesManagerRepo customerSalesManagerRepo;

    public BrokerDashboardResponse getDashboard(LocalDate fromDate, LocalDate toDate) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();

        Set<Long> allowedPartyIds = new HashSet<>();
        Set<Long> allowedRetailerIds = new HashSet<>();
        boolean isRestricted = false;

        if (user.getActiveRole() == Roles.SALE_MANAGER) {
            isRestricted = true;
            List<CustomerSalesManager> assignments = customerSalesManagerRepo.findAllBySalesManagerIdAndDeletedFalse(user.getId());
            assignments.forEach(a -> allowedPartyIds.add(a.getCustomerId()));

            if (!allowedPartyIds.isEmpty()) {
                retailerRepo.findAllByAssociatedTraderInAndDeletedFalse(allowedPartyIds)
                        .forEach(r -> allowedRetailerIds.add(r.getId()));
            }
        }

        final boolean restricted = isRestricted;
        final Set<Long> pIds = allowedPartyIds;
        final Set<Long> rIds = allowedRetailerIds;

        // Current date calculations for fixed requirements
        LocalDate today = LocalDate.now();
        LocalDate startOfCurrentMonth = today.withDayOfMonth(1);
        LocalDate endOfCurrentMonth = today.withDayOfMonth(today.lengthOfMonth());

        // Rolling year calculations (Current month + previous 11 months)
        LocalDate startOfRollingYear = endOfCurrentMonth.minusMonths(11).withDayOfMonth(1);

        // Helper to determine fetch range (union of requested range and rolling year)
        LocalDate fetchFromDate = fromDate.isBefore(startOfRollingYear) ? fromDate : startOfRollingYear;
        LocalDate fetchToDate = toDate.isAfter(endOfCurrentMonth) ? toDate : endOfCurrentMonth;

        // Get all orders in the date range (Extended to cover Current Year)
        CompletableFuture<List<Order>> ordersFuture = CompletableFuture.supplyAsync(() -> {
            List<Order> orders = orderRepo.findAllByOrderDateBetweenAndDeletedFalse(fetchFromDate, fetchToDate);
            if (restricted) {
                return orders.stream()
                        .filter(o -> {
                            // Metrics: Distributor and Retailer combined logic
                            if (o.getDistributorId() != null && pIds.contains(o.getDistributorId())) return true;
                            return o.getRetailerId() != null && rIds.contains(o.getRetailerId());
                        })
                        .collect(Collectors.toList());
            }
            return orders;
        });

        // Get all monthly goals for the period (Extended to cover Current Year)
        int fromMonth = fetchFromDate.getMonthValue();
        int toMonth = fetchToDate.getMonthValue();
        int fromYear = fetchFromDate.getYear();
        int toYear = fetchToDate.getYear();

        CompletableFuture<List<MonthlyGoal>> monthlyGoalsFuture = CompletableFuture.supplyAsync(() -> {
            List<MonthlyGoal> goals = getMonthlyGoalsForPeriod(fromMonth, toMonth, fromYear, toYear);
            if (restricted) {
                return goals.stream()
                        .filter(g -> {
                            if (g.getPartyId() == null) return false;
                            return pIds.contains(g.getPartyId()) || rIds.contains(g.getPartyId());
                        })
                        .collect(Collectors.toList());
            }
            return goals;
        });

        CompletableFuture.allOf(ordersFuture, monthlyGoalsFuture).join();

        List<Order> allOrders = ordersFuture.join();
        List<MonthlyGoal> allMonthlyGoals = monthlyGoalsFuture.join();

        // Get monthly goal products
        Set<Long> monthlyGoalIds = allMonthlyGoals.stream().map(MonthlyGoal::getId).collect(Collectors.toSet());
        List<MonthlyGoalProductBase> allMonthlyGoalProducts = monthlyGoalProductBaseRepo
                .findAllByMonthlyGoalIdInAndDeletedFalse(monthlyGoalIds);


        // Filter for Current Month Metrics
        List<Order> currentMonthOrders = allOrders.stream()
                .filter(o -> !o.getOrderDate().isBefore(startOfCurrentMonth) && !o.getOrderDate().isAfter(endOfCurrentMonth))
                .collect(Collectors.toList());

        List<MonthlyGoal> currentMonthGoals = allMonthlyGoals.stream()
                .filter(g -> g.getMonthOfYear() == startOfCurrentMonth.getMonthValue() && g.getYear() == startOfCurrentMonth.getYear())
                .collect(Collectors.toList());
        Set<Long> currentMonthGoalIds = currentMonthGoals.stream().map(MonthlyGoal::getId).collect(Collectors.toSet());
        List<MonthlyGoalProductBase> currentMonthGoalProducts = allMonthlyGoalProducts.stream()
                .filter(p -> currentMonthGoalIds.contains(p.getMonthlyGoalId()))
                .collect(Collectors.toList());

        // Calculate key metrics (Only for Current Month)
        BrokerDashboardResponse.KeyMetrics keyMetrics = calculateKeyMetrics(currentMonthOrders, currentMonthGoalProducts);

        // Filter for Request Range (for Trends and Top Customers)
        List<Order> rangeOrders = allOrders.stream()
                .filter(o -> !o.getOrderDate().isBefore(fromDate) && !o.getOrderDate().isAfter(toDate))
                .collect(Collectors.toList());

        // This filtering for Goals is tricky because they are month-based.
        // But for performance trends we pass the list and valid dates.

        // Calculate performance trends (Uses requested range)
        List<BrokerDashboardResponse.PerformanceTrend> performanceTrends =
                calculatePerformanceTrends(rangeOrders, allMonthlyGoals, allMonthlyGoalProducts, fromDate, toDate);

        // Calculate top customers (Uses requested range)
        List<BrokerDashboardResponse.TopCustomer> topCustomers = calculateTopCustomers(rangeOrders, allMonthlyGoals, allMonthlyGoalProducts);

        // Calculate recent monthly targets (Uses Rolling Year: Current + Previous 11 months)
        List<BrokerDashboardResponse.MonthlyTarget> recentMonthlyTargets =
                calculateRecentMonthlyTargets(allOrders, allMonthlyGoals, allMonthlyGoalProducts, startOfRollingYear, endOfCurrentMonth);

        return BrokerDashboardResponse.builder()
                .keyMetrics(keyMetrics)
                .performanceTrends(performanceTrends)
                .topCustomers(topCustomers)
                .recentMonthlyTargets(recentMonthlyTargets)
                .build();
    }

    private List<MonthlyGoal> getMonthlyGoalsForPeriod(int fromMonth, int toMonth, int fromYear, int toYear) {
        List<MonthlyGoal> allGoals = new ArrayList<>();

        if (fromYear == toYear) {
            // Same year, fetch goals for months in between
            for (int month = fromMonth; month <= toMonth; month++) {
                allGoals.addAll(monthlyGoalRepo.findAllByMonthOfYearAndYearAndDeletedFalse(month, fromYear));
            }
        } else {
            // Different years
            // Goals from fromYear
            for (int month = fromMonth; month <= 12; month++) {
                allGoals.addAll(monthlyGoalRepo.findAllByMonthOfYearAndYearAndDeletedFalse(month, fromYear));
            }
            // Goals from toYear
            for (int month = 1; month <= toMonth; month++) {
                allGoals.addAll(monthlyGoalRepo.findAllByMonthOfYearAndYearAndDeletedFalse(month, toYear));
            }
        }
        return allGoals;
    }

    private BrokerDashboardResponse.KeyMetrics calculateKeyMetrics(List<Order> orders,
                                                                   List<MonthlyGoalProductBase> monthlyGoalProducts) {
        BigDecimal mySales = orders.stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.DELIVERED)
                .map(o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal targetSales = monthlyGoalProducts.stream()
                .map(m -> m.getTargetAmount() != null ? m.getTargetAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal achievementPercentage = targetSales.compareTo(BigDecimal.ZERO) > 0
                ? mySales.multiply(BigDecimal.valueOf(100)).divide(targetSales, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Completed orders (DELIVERED)
        List<Order> completedOrders = orders.stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.DELIVERED)
                .toList();
        int completedOrdersCount = completedOrders.size();
        BigDecimal completedOrdersValue = completedOrders.stream()
                .map(o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Pending orders (PENDING + DISPATCHED)
        List<Order> pendingOrders = orders.stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.PENDING || o.getOrderStatus() == OrderStatus.DISPATCHED)
                .toList();
        int pendingOrdersCount = pendingOrders.size();
        BigDecimal pendingOrdersValue = pendingOrders.stream()
                .map(o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return BrokerDashboardResponse.KeyMetrics.builder()
                .mySales(mySales)
                .targetSales(targetSales)
                .achievementPercentage(achievementPercentage)
                .completedOrders(completedOrdersCount)
                .completedOrdersValue(completedOrdersValue)
                .pendingOrders(pendingOrdersCount)
                .pendingOrdersValue(pendingOrdersValue)
                .build();
    }

    private List<BrokerDashboardResponse.PerformanceTrend> calculatePerformanceTrends(
            List<Order> orders,
            List<MonthlyGoal> monthlyGoals,
            List<MonthlyGoalProductBase> monthlyGoalProducts,
            LocalDate fromDate,
            LocalDate toDate) {

        List<BrokerDashboardResponse.PerformanceTrend> trends = new ArrayList<>();

        // Group orders by month-year
        Map<String, BigDecimal> ordersByMonth = orders.stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.DELIVERED)
                .collect(Collectors.groupingBy(
                        o -> o.getOrderDate().getMonthValue() + "-" + o.getOrderDate().getYear(),
                        Collectors.mapping(
                                o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Group monthly goal products by monthly goal id
        Map<Long, BigDecimal> targetByMonthlyGoalId = monthlyGoalProducts.stream()
                .collect(Collectors.groupingBy(
                        MonthlyGoalProductBase::getMonthlyGoalId,
                        Collectors.mapping(
                                m -> m.getTargetAmount() != null ? m.getTargetAmount() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Group targets by month-year
        Map<String, BigDecimal> targetsByMonth = monthlyGoals.stream()
                .collect(Collectors.groupingBy(
                        g -> g.getMonthOfYear() + "-" + g.getYear(),
                        Collectors.mapping(
                                g -> targetByMonthlyGoalId.getOrDefault(g.getId(), BigDecimal.ZERO),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Generate trends for each month in range
        LocalDate current = fromDate.withDayOfMonth(1);
        while (!current.isAfter(toDate)) {
            String key = current.getMonthValue() + "-" + current.getYear();
            String monthName = current.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);

            trends.add(BrokerDashboardResponse.PerformanceTrend.builder()
                    .month(monthName)
                    .monthNumber(current.getMonthValue())
                    .year(current.getYear())
                    .target(targetsByMonth.getOrDefault(key, BigDecimal.ZERO))
                    .achieved(ordersByMonth.getOrDefault(key, BigDecimal.ZERO))
                    .build());

            current = current.plusMonths(1);
        }

        return trends;
    }

    private List<BrokerDashboardResponse.TopCustomer> calculateTopCustomers(
            List<Order> orders,
            List<MonthlyGoal> monthlyGoals,
            List<MonthlyGoalProductBase> monthlyGoalProducts) {

        List<BrokerDashboardResponse.TopCustomer> topCustomers = new ArrayList<>();

        // Group orders by retailer
        Map<Long, BigDecimal> retailerSales = orders.stream()
                .filter(o -> o.getRetailerId() != null)
                .collect(Collectors.groupingBy(
                        Order::getRetailerId,
                        Collectors.mapping(
                                o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Group orders by distributor
        Map<Long, BigDecimal> distributorSales = orders.stream()
                .filter(o -> o.getDistributorId() != null)
//                .filter(o -> o.getDistributorId() != null && o.getOrderStatus() == OrderStatus.DELIVERED)
                .collect(Collectors.groupingBy(
                        Order::getDistributorId,
                        Collectors.mapping(
                                o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Group targets by party
        Map<Long, BigDecimal> targetByMonthlyGoalId = monthlyGoalProducts.stream()
                .collect(Collectors.groupingBy(
                        MonthlyGoalProductBase::getMonthlyGoalId,
                        Collectors.mapping(
                                m -> m.getTargetAmount() != null ? m.getTargetAmount() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        Map<Long, BigDecimal> partyTargets = monthlyGoals.stream()
                .filter(g -> g.getPartyId() != null)
                .collect(Collectors.groupingBy(
                        MonthlyGoal::getPartyId,
                        Collectors.mapping(
                                g -> targetByMonthlyGoalId.getOrDefault(g.getId(), BigDecimal.ZERO),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Fetch retailer info
        Set<Long> retailerIds = retailerSales.keySet();
        if (!retailerIds.isEmpty()) {
            List<Retailer> retailers = retailerRepo.findAllByIdInAndDeletedFalse(retailerIds);
            for (Retailer retailer : retailers) {
                BigDecimal achieved = retailerSales.getOrDefault(retailer.getId(), BigDecimal.ZERO);
                BigDecimal target = partyTargets.getOrDefault(retailer.getId(), BigDecimal.ZERO);
                BigDecimal percentage = target.compareTo(BigDecimal.ZERO) > 0
                        ? achieved.multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                topCustomers.add(BrokerDashboardResponse.TopCustomer.builder()
                        .customerId(retailer.getId())
                        .customerName(retailer.getName())
                        .customerType("Retailer")
                        .target(target)
                        .achieved(achieved)
                        .achievementPercentage(percentage)
                        .build());
            }
        }

        // Fetch distributor info
        Set<Long> distributorIds = distributorSales.keySet();
        if (!distributorIds.isEmpty()) {
            List<Customer> customers = customerRepo.findAllByIdInAndSalesSupplierTrueAndDeletedFalse(distributorIds);
            for (Customer customer : customers) {
                BigDecimal achieved = distributorSales.getOrDefault(customer.getId(), BigDecimal.ZERO);
                BigDecimal target = partyTargets.getOrDefault(customer.getId(), BigDecimal.ZERO);
                BigDecimal percentage = target.compareTo(BigDecimal.ZERO) > 0
                        ? achieved.multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                topCustomers.add(BrokerDashboardResponse.TopCustomer.builder()
                        .customerId(customer.getId())
                        .customerName(customer.getName())
                        .customerType("Distributor")
                        .target(target)
                        .achieved(achieved)
                        .achievementPercentage(percentage)
                        .build());
            }
        }

        // Sort by achievement percentage descending and limit to top 10
        return topCustomers.stream()
                .sorted((a, b) -> b.getAchievementPercentage().compareTo(a.getAchievementPercentage()))
                .limit(10)
                .collect(Collectors.toList());
    }

    private List<BrokerDashboardResponse.MonthlyTarget> calculateRecentMonthlyTargets(
            List<Order> orders,
            List<MonthlyGoal> monthlyGoals,
            List<MonthlyGoalProductBase> monthlyGoalProducts,
            LocalDate fromDate,
            LocalDate toDate) {

        List<BrokerDashboardResponse.MonthlyTarget> monthlyTargets = new ArrayList<>();

        // Group orders by month-year
        Map<String, BigDecimal> ordersByMonth = orders.stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.DELIVERED)
                .collect(Collectors.groupingBy(
                        o -> o.getOrderDate().getMonthValue() + "-" + o.getOrderDate().getYear(),
                        Collectors.mapping(
                                o -> o.getOrderValue() != null ? o.getOrderValue() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Group monthly goal products by monthly goal id
        Map<Long, BigDecimal> targetByMonthlyGoalId = monthlyGoalProducts.stream()
                .collect(Collectors.groupingBy(
                        MonthlyGoalProductBase::getMonthlyGoalId,
                        Collectors.mapping(
                                m -> m.getTargetAmount() != null ? m.getTargetAmount() : BigDecimal.ZERO,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Group targets by month-year
        Map<String, BigDecimal> targetsByMonth = monthlyGoals.stream()
                .collect(Collectors.groupingBy(
                        g -> g.getMonthOfYear() + "-" + g.getYear(),
                        Collectors.mapping(
                                g -> targetByMonthlyGoalId.getOrDefault(g.getId(), BigDecimal.ZERO),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        // Generate targets for each month in range
        LocalDate current = fromDate.withDayOfMonth(1);
        while (!current.isAfter(toDate)) {
            String key = current.getMonthValue() + "-" + current.getYear();
            String monthName = current.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);

            BigDecimal target = targetsByMonth.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal achieved = ordersByMonth.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal percentage = target.compareTo(BigDecimal.ZERO) > 0
                    ? achieved.multiply(BigDecimal.valueOf(100)).divide(target, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            monthlyTargets.add(BrokerDashboardResponse.MonthlyTarget.builder()
                    .month(monthName)
                    .monthNumber(current.getMonthValue())
                    .year(current.getYear())
                    .target(target)
                    .achieved(achieved)
                    .achievementPercentage(percentage)
                    .build());

            current = current.plusMonths(1);
        }

        // Sort by most recent first
        Collections.reverse(monthlyTargets);
        return monthlyTargets;
    }
}

