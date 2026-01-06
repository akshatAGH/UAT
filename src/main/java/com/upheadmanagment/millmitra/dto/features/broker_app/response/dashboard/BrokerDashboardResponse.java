/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.dashboard;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BrokerDashboardResponse {

    private KeyMetrics keyMetrics;
    private List<PerformanceTrend> performanceTrends;
    private List<TopCustomer> topCustomers;
    private List<MonthlyTarget> recentMonthlyTargets;

    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class KeyMetrics {
        private BigDecimal mySales;
        private BigDecimal targetSales;
        private BigDecimal achievementPercentage;
        private Integer completedOrders;
        private BigDecimal completedOrdersValue;
        private Integer pendingOrders;
        private BigDecimal pendingOrdersValue;
    }

    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PerformanceTrend {
        private String month;
        private int monthNumber;
        private int year;
        private BigDecimal target;
        private BigDecimal achieved;
    }

    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TopCustomer {
        private Long customerId;
        private String customerName;
        private String customerType; // Retailer, Distributor, Broker
        private BigDecimal target;
        private BigDecimal achieved;
        private BigDecimal achievementPercentage;
    }

    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MonthlyTarget {
        private String month;
        private int monthNumber;
        private int year;
        private BigDecimal target;
        private BigDecimal achieved;
        private BigDecimal achievementPercentage;
    }
}

