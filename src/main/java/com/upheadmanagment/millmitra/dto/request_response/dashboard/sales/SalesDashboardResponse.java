/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.dashboard.sales;

import java.time.LocalDate;
import java.util.List;

public record SalesDashboardResponse(
        LocalDate requestDate,
        List<Long> millIds,
        SoldPosition soldPosition,
        LiftingDashboard liftingDashboard,
        PriceDashboard priceDashboard
) {
    public record SoldPosition(
            double totalStockBags,
            double totalSoldBags,
            double stockVsSaleRatio,
            List<ProductStockSale> products,
            List<ProductStockSale> highlightedProducts,
            ProductStockSale maidaBlue,
            ProductStockSale maidaGreen
    ) {
    }

    public record ProductStockSale(
            Long productId,
            String productName,
            double bagWeightKg,
            double stockBags,
            double soldBags,
            double stockDisplayQty,
            double soldDisplayQty,
            String displayUnit
    ) {
    }

    public record LiftingDashboard(
            List<ProductLifting> products,
            List<ProductDailyLifting> dailyLifting
    ) {
    }

    public record ProductLifting(
            Long productId,
            String productName,
            double bagWeightKg,
            double avg7Days,
            double avg14Days,
            double patternChangePercent,
            double forecastNextDay,
            String displayUnit
    ) {
    }

    public record ProductDailyLifting(
            LocalDate date,
            Long productId,
            String productName,
            double quantity,
            String displayUnit
    ) {
    }

    public record PriceDashboard(
            List<ProductPaddaPrice> paddaPrice,
            List<ProductPaddaPrice> highlightedPaddaPrice,
            List<ProductSalePrice> yesterdaySalePrice,
            List<ProductSalePrice> highlightedYesterdaySalePrice
    ) {
    }

    public record ProductPaddaPrice(
            Long productId,
            String productName,
            double bagWeightKg,
            double todayPricePerQuintal,
            double movingAvg7DaysPerQuintal,
            double movingAvg14DaysPerQuintal
    ) {
    }

    public record ProductSalePrice(
            Long productId,
            String productName,
            double bagWeightKg,
            double yesterdayAvgPricePerBag,
            double yesterdayAvgPricePerQuintal,
            double yesterdaySoldBags
    ) {
    }
}

