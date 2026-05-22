/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.sales.SalesDashboardResponse;
import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.inventory.StockStatement;
import com.upheadmanagment.millmitra.entity.production.SmallPacking;
import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.repository.dispatch.DeliveryLogRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchProductsRecordRepo;
import com.upheadmanagment.millmitra.repository.inventory.StockStatementRepo;
import com.upheadmanagment.millmitra.repository.production.SmallPackingRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.DirectSaudaProductRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductBhaavBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.PurchaseOrderInformationRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalesDashboardService {

    private static final int SCALE = 5;

    private final DispatchDeliveryRepo dispatchDeliveryRepo;
    private final DeliveryLogRepo deliveryLogRepo;
    private final DispatchProductsRecordRepo dispatchProductsRecordRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final ProductBhaavBookRepo productBhaavBookRepo;
    private final StockStatementRepo stockStatementRepo;
    private final SmallPackingRepo smallPackingRepo;
    private final PurchaseOrderInformationRepo purchaseOrderInformationRepo;
    private final DirectSaudaProductRepo directSaudaProductRepo;
    private final ProductSaudaResponseRepo productSaudaResponseRepo;
    private final UserAuthProvider userAuthProvider;
    private final ObjectMapper objectMapper;

    @SneakyThrows
    public SalesDashboardResponse getSalesDashboard(Long millId, LocalDate requestDate) {
        LocalDate targetDate = Objects.requireNonNullElse(requestDate, LocalDate.now());
        List<Long> millIds = resolveMillIds(millId);
        if (millIds.isEmpty()) {
            return new SalesDashboardResponse(
                    targetDate,
                    millIds,
                    new SalesDashboardResponse.SoldPosition(0.0, 0.0, 0.0, List.of(), List.of(), null, null),
                    new SalesDashboardResponse.LiftingDashboard(List.of(), List.of()),
                    new SalesDashboardResponse.PriceDashboard(List.of(), List.of(), List.of(), List.of())
            );
        }

        String millIdsJson = objectMapper.writeValueAsString(millIds);
        Map<Long, ProductBagMapping> productById = productBagMappingRepo.findAllByDeletedFalse().stream()
                .collect(Collectors.toMap(ProductBagMapping::getId, p -> p, (a, b) -> a));

        LocalDateTime endOfTargetDay = targetDate.atTime(LocalTime.MAX);
        Map<Long, BigDecimal> stockByProduct = collectStockSnapshot(endOfTargetDay, millIdsJson);

        DispatchContext dispatchContext = collectDispatchContext(targetDate.minusDays(13), targetDate, millIdsJson);
        Map<Long, BigDecimal> soldTodayByProduct = dispatchContext.dailyProductQuantityBags()
                .getOrDefault(targetDate, Map.of());

        SalesDashboardResponse.SoldPosition soldPosition = buildSoldPosition(
                productById,
                stockByProduct,
                soldTodayByProduct
        );

        SalesDashboardResponse.LiftingDashboard liftingDashboard = buildLiftingDashboard(
                targetDate,
                productById,
                dispatchContext.dailyProductQuantityBags()
        );

        SalesDashboardResponse.PriceDashboard priceDashboard = buildPriceDashboard(
                targetDate,
                millIdsJson,
                productById,
                dispatchContext.dispatchEntries()
        );

        return new SalesDashboardResponse(
                targetDate,
                millIds,
                soldPosition,
                liftingDashboard,
                priceDashboard
        );
    }

    private List<Long> resolveMillIds(Long millId) {
        if (millId != null) {
            return List.of(millId);
        }
        return Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
    }

    private Map<Long, BigDecimal> collectStockSnapshot(LocalDateTime requestDate, String millIdsJson) {
        Map<Long, StockStatement> latestStockStatementByProduct = stockStatementRepo
                .findAllSnapshotsBeforeAndMillIds(requestDate, millIdsJson)
                .stream()
                .collect(Collectors.toMap(
                        StockStatement::getProductBagMappingId,
                        s -> s,
                        (a, b) -> isAfter(b.getCreatedAt(), a.getCreatedAt()) ? b : a
                ));

        Map<Long, SmallPacking> latestSmallPackingByProduct = smallPackingRepo
                .findAllSnapshotsBeforeAndMillIds(requestDate, millIdsJson)
                .stream()
                .collect(Collectors.toMap(
                        s -> s.getProduct().getId(),
                        s -> s,
                        (a, b) -> isAfter(b.getCreatedAt(), a.getCreatedAt()) ? b : a
                ));

        Set<Long> allProducts = new HashSet<>();
        allProducts.addAll(latestStockStatementByProduct.keySet());
        allProducts.addAll(latestSmallPackingByProduct.keySet());

        Map<Long, BigDecimal> stockByProduct = new HashMap<>();
        for (Long productId : allProducts) {
            StockStatement stockStatement = latestStockStatementByProduct.get(productId);
            SmallPacking smallPacking = latestSmallPackingByProduct.get(productId);

            BigDecimal stockFromStatement = stockStatement == null ? null :
                    stockStatement.getClosing() != null
                            ? safe(stockStatement.getClosing())
                            : safe(stockStatement.getOpening())
                                    .add(safe(stockStatement.getProduction()))
                                    .add(safe(stockStatement.getRepackagingIn()))
                                    .subtract(safe(stockStatement.getDispatch()))
                                    .add(safe(stockStatement.getAdjustment()));

            BigDecimal stockFromSmallPacking = smallPacking == null ? null :
                    safe(smallPacking.getOpening())
                            .add(safe(smallPacking.getProduction()))
                            .subtract(safe(smallPacking.getDelivery()));

            BigDecimal finalStock;
            if (stockFromStatement != null && stockFromSmallPacking != null) {
                finalStock = isAfter(smallPacking.getCreatedAt(), stockStatement.getCreatedAt())
                        ? stockFromSmallPacking
                        : stockFromStatement;
            } else if (stockFromStatement != null) {
                finalStock = stockFromStatement;
            } else if (stockFromSmallPacking != null) {
                finalStock = stockFromSmallPacking;
            } else {
                finalStock = BigDecimal.ZERO;
            }

            stockByProduct.put(productId, finalStock);
        }
        return stockByProduct;
    }

    private DispatchContext collectDispatchContext(LocalDate startDate, LocalDate endDate, String millIdsJson) {
        LocalDateTime from = startDate.atStartOfDay();
        LocalDateTime to = endDate.atTime(LocalTime.MAX);

        List<DispatchDelivery> dispatchDeliveries = dispatchDeliveryRepo
                .findAllByCreatedAtBetweenAndMillIdsInAndDeletedFalse(from, to, millIdsJson);
        if (dispatchDeliveries.isEmpty()) {
            return new DispatchContext(List.of(), Map.of(), List.of());
        }

        Map<Long, DispatchDelivery> dispatchById = dispatchDeliveries.stream()
                .collect(Collectors.toMap(DispatchDelivery::getId, d -> d, (a, b) -> a));

        List<DeliveryLog> deliveryLogs = deliveryLogRepo.findAllByDispatchDeliveryIdInAndDeletedFalse(
                dispatchDeliveries.stream().map(DispatchDelivery::getId).toList()
        );
        if (deliveryLogs.isEmpty()) {
            return new DispatchContext(dispatchDeliveries, Map.of(), List.of());
        }

        Map<Long, DeliveryLog> deliveryLogById = deliveryLogs.stream()
                .collect(Collectors.toMap(DeliveryLog::getId, d -> d, (a, b) -> a));

        List<DispatchProductsRecord> dispatchProductsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdInAndDeletedFalse(
                deliveryLogs.stream().map(DeliveryLog::getId).toList()
        );

        Map<LocalDate, Map<Long, BigDecimal>> dailyProductQuantityBags = new HashMap<>();
        List<DispatchEntry> entries = new ArrayList<>();

        for (DispatchProductsRecord record : dispatchProductsRecords) {
            DeliveryLog deliveryLog = deliveryLogById.get(record.getDeliveryLogId());
            if (deliveryLog == null) {
                continue;
            }

            DispatchDelivery dispatch = dispatchById.get(deliveryLog.getDispatchDeliveryId());
            if (dispatch == null || dispatch.getCreatedAt() == null) {
                continue;
            }

            LocalDate dispatchDate = dispatch.getCreatedAt().toLocalDate();
            BigDecimal quantity = safe(record.getQuantity());
            dailyProductQuantityBags
                    .computeIfAbsent(dispatchDate, d -> new HashMap<>())
                    .merge(record.getProductId(), quantity, BigDecimal::add);

            entries.add(new DispatchEntry(dispatch, record, dispatchDate));
        }

        return new DispatchContext(dispatchDeliveries, dailyProductQuantityBags, entries);
    }

    private SalesDashboardResponse.SoldPosition buildSoldPosition(Map<Long, ProductBagMapping> productById,
                                                                  Map<Long, BigDecimal> stockByProduct,
                                                                  Map<Long, BigDecimal> soldTodayByProduct) {
        Set<Long> relevantProductIds = new HashSet<>();
        relevantProductIds.addAll(stockByProduct.keySet());
        relevantProductIds.addAll(soldTodayByProduct.keySet());

        List<SalesDashboardResponse.ProductStockSale> productStockSales = new ArrayList<>();
        for (Long productId : relevantProductIds) {
            ProductBagMapping product = productById.get(productId);
            if (product == null || product.getProduct() == null) {
                continue;
            }

            String productName = product.getProduct().getProductName();
            double bagWeight = product.getBagWeight() != null ? product.getBagWeight() : 0.0;
            BigDecimal stockBags = safe(stockByProduct.get(productId));
            BigDecimal soldBags = safe(soldTodayByProduct.get(productId));

            String displayUnit = determineUnit(productName);
            BigDecimal stockDisplay = convertBagsToDisplayUnit(stockBags, bagWeight, productName);
            BigDecimal soldDisplay = convertBagsToDisplayUnit(soldBags, bagWeight, productName);

            productStockSales.add(new SalesDashboardResponse.ProductStockSale(
                    productId,
                    productName,
                    bagWeight,
                    stockBags.doubleValue(),
                    soldBags.doubleValue(),
                    stockDisplay.doubleValue(),
                    soldDisplay.doubleValue(),
                    displayUnit
            ));
        }

        productStockSales.sort(Comparator.comparing(SalesDashboardResponse.ProductStockSale::productName, String.CASE_INSENSITIVE_ORDER));

        List<SalesDashboardResponse.ProductStockSale> highlightedProducts = pickSoldHighlights(productStockSales);
        SalesDashboardResponse.ProductStockSale maidaBlue = productStockSales.stream()
                .filter(p -> isMaidaBlue(p.productName()))
                .findFirst()
                .orElseGet(() -> highlightedProducts.stream().findFirst().orElse(null));
        SalesDashboardResponse.ProductStockSale maidaGreen = productStockSales.stream()
                .filter(p -> isMaidaGreen(p.productName()))
                .findFirst()
                .orElseGet(() -> highlightedProducts.stream().skip(1).findFirst().orElse(null));

        BigDecimal totalStockBags = productStockSales.stream()
                .map(p -> BigDecimal.valueOf(p.stockBags()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalSoldBags = productStockSales.stream()
                .map(p -> BigDecimal.valueOf(p.soldBags()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ratio = totalSoldBags.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : totalStockBags.divide(totalSoldBags, SCALE, RoundingMode.HALF_UP);

        return new SalesDashboardResponse.SoldPosition(
                totalStockBags.doubleValue(),
                totalSoldBags.doubleValue(),
                ratio.doubleValue(),
                productStockSales,
                highlightedProducts,
                maidaBlue,
                maidaGreen
        );
    }

    private SalesDashboardResponse.LiftingDashboard buildLiftingDashboard(LocalDate targetDate,
                                                                          Map<Long, ProductBagMapping> productById,
                                                                          Map<LocalDate, Map<Long, BigDecimal>> dailyProductQuantityBags) {
        Set<Long> productIds = dailyProductQuantityBags.values().stream()
                .flatMap(m -> m.keySet().stream())
                .collect(Collectors.toSet());

        List<SalesDashboardResponse.ProductLifting> products = new ArrayList<>();
        for (Long productId : productIds) {
            ProductBagMapping product = productById.get(productId);
            if (product == null || product.getProduct() == null) {
                continue;
            }

            String productName = product.getProduct().getProductName();
            double bagWeight = product.getBagWeight() != null ? product.getBagWeight() : 0.0;
            Map<LocalDate, BigDecimal> productDailyBags = new HashMap<>();
            for (int i = 0; i < 14; i++) {
                LocalDate date = targetDate.minusDays(i);
                BigDecimal dayQty = dailyProductQuantityBags
                        .getOrDefault(date, Map.of())
                        .getOrDefault(productId, BigDecimal.ZERO);
                productDailyBags.put(date, dayQty);
            }

            BigDecimal avg7Bags = averageWindow(productDailyBags, targetDate, 7, 0);
            BigDecimal avg14Bags = averageWindow(productDailyBags, targetDate, 14, 0);
            BigDecimal prev7Bags = averageWindow(productDailyBags, targetDate, 7, 7);

            BigDecimal changePercent;
            if (prev7Bags.compareTo(BigDecimal.ZERO) == 0) {
                changePercent = avg7Bags.compareTo(BigDecimal.ZERO) > 0 ? BigDecimal.valueOf(100) : BigDecimal.ZERO;
            } else {
                changePercent = avg7Bags.subtract(prev7Bags)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(prev7Bags, SCALE, RoundingMode.HALF_UP);
            }

            BigDecimal forecastNextDayBags = avg7Bags.add(avg7Bags.subtract(prev7Bags));
            if (forecastNextDayBags.compareTo(BigDecimal.ZERO) < 0) {
                forecastNextDayBags = BigDecimal.ZERO;
            }

            String displayUnit = determineUnit(productName);
            products.add(new SalesDashboardResponse.ProductLifting(
                    productId,
                    productName,
                    bagWeight,
                    convertBagsToDisplayUnit(avg7Bags, bagWeight, productName).doubleValue(),
                    convertBagsToDisplayUnit(avg14Bags, bagWeight, productName).doubleValue(),
                    changePercent.doubleValue(),
                    convertBagsToDisplayUnit(forecastNextDayBags, bagWeight, productName).doubleValue(),
                    displayUnit
            ));
        }

        products.sort(Comparator.comparing(SalesDashboardResponse.ProductLifting::productName, String.CASE_INSENSITIVE_ORDER));

        List<SalesDashboardResponse.ProductDailyLifting> dailyLifting = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            LocalDate date = targetDate.minusDays(i);
            Map<Long, BigDecimal> dayInfo = dailyProductQuantityBags.getOrDefault(date, Map.of());
            for (Map.Entry<Long, BigDecimal> entry : dayInfo.entrySet()) {
                if (entry.getValue().compareTo(BigDecimal.ZERO) == 0) {
                    continue;
                }

                ProductBagMapping product = productById.get(entry.getKey());
                if (product == null || product.getProduct() == null) {
                    continue;
                }

                String productName = product.getProduct().getProductName();
                dailyLifting.add(new SalesDashboardResponse.ProductDailyLifting(
                        date,
                        entry.getKey(),
                        productName,
                        convertBagsToDisplayUnit(entry.getValue(), product.getBagWeight() != null ? product.getBagWeight() : 0.0, productName).doubleValue(),
                        determineUnit(productName)
                ));
            }
        }
        dailyLifting.sort(
                Comparator.comparing(SalesDashboardResponse.ProductDailyLifting::date)
                        .reversed()
                        .thenComparing(SalesDashboardResponse.ProductDailyLifting::productName, String.CASE_INSENSITIVE_ORDER)
        );

        return new SalesDashboardResponse.LiftingDashboard(products, dailyLifting);
    }

    private SalesDashboardResponse.PriceDashboard buildPriceDashboard(LocalDate targetDate,
                                                                      String millIdsJson,
                                                                      Map<Long, ProductBagMapping> productById,
                                                                      List<DispatchEntry> dispatchEntries) {
        LocalDateTime start14 = targetDate.minusDays(13).atStartOfDay();
        LocalDateTime endDateTime = targetDate.atTime(LocalTime.MAX);

        List<ProductBhaavBook> bhaavBooks = productBhaavBookRepo
                .findAllByCreatedAtBetweenAndMillIdsAndDeletedFalse(start14, endDateTime, millIdsJson);

        Map<Long, Map<LocalDate, List<BigDecimal>>> pricesPerProductPerDay = new HashMap<>();
        Map<Long, TimedValue> todayLatestPrice = new HashMap<>();

        for (ProductBhaavBook bhaavBook : bhaavBooks) {
            if (bhaavBook.getCreatedAt() == null || bhaavBook.getProductPriceListPerQuintal() == null) {
                continue;
            }

            LocalDate day = bhaavBook.getCreatedAt().toLocalDate();
            for (Map.Entry<Long, BigDecimal> entry : bhaavBook.getProductPriceListPerQuintal().entrySet()) {
                if (entry.getValue() == null) {
                    continue;
                }

                pricesPerProductPerDay
                        .computeIfAbsent(entry.getKey(), k -> new HashMap<>())
                        .computeIfAbsent(day, d -> new ArrayList<>())
                        .add(entry.getValue());

                if (day.equals(targetDate)) {
                    TimedValue timedValue = todayLatestPrice.get(entry.getKey());
                    if (timedValue == null || isAfter(bhaavBook.getCreatedAt(), timedValue.time())) {
                        todayLatestPrice.put(entry.getKey(), new TimedValue(bhaavBook.getCreatedAt(), entry.getValue()));
                    }
                }
            }
        }

        List<SalesDashboardResponse.ProductPaddaPrice> paddaPrices = new ArrayList<>();
        for (Map.Entry<Long, Map<LocalDate, List<BigDecimal>>> productEntry : pricesPerProductPerDay.entrySet()) {
            ProductBagMapping product = productById.get(productEntry.getKey());
            if (product == null || product.getProduct() == null) {
                continue;
            }

            Map<LocalDate, BigDecimal> dayAverage = new HashMap<>();
            for (Map.Entry<LocalDate, List<BigDecimal>> dayEntry : productEntry.getValue().entrySet()) {
                BigDecimal avg = dayEntry.getValue().stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(dayEntry.getValue().size()), SCALE, RoundingMode.HALF_UP);
                dayAverage.put(dayEntry.getKey(), avg);
            }

            BigDecimal moving7 = movingAverage(dayAverage, targetDate, 7);
            BigDecimal moving14 = movingAverage(dayAverage, targetDate, 14);
            BigDecimal today = todayLatestPrice.getOrDefault(productEntry.getKey(), new TimedValue(null, BigDecimal.ZERO)).value();

            paddaPrices.add(new SalesDashboardResponse.ProductPaddaPrice(
                    productEntry.getKey(),
                    product.getProduct().getProductName(),
                    product.getBagWeight() != null ? product.getBagWeight() : 0.0,
                    today.doubleValue(),
                    moving7.doubleValue(),
                    moving14.doubleValue()
            ));
        }
        paddaPrices.sort(Comparator.comparing(SalesDashboardResponse.ProductPaddaPrice::productName, String.CASE_INSENSITIVE_ORDER));

        List<SalesDashboardResponse.ProductPaddaPrice> highlightedPaddaPrices = pickPaddaHighlights(paddaPrices);
        List<SalesDashboardResponse.ProductSalePrice> yesterdaySalePrice = buildYesterdaySalePrice(targetDate, dispatchEntries, productById);
        List<SalesDashboardResponse.ProductSalePrice> highlightedYesterdaySalePrice = yesterdaySalePrice.stream()
                .filter(p -> highlightedPaddaPrices.stream().anyMatch(h -> Objects.equals(h.productId(), p.productId())))
                .toList();

        return new SalesDashboardResponse.PriceDashboard(
                paddaPrices,
                highlightedPaddaPrices,
                yesterdaySalePrice,
                highlightedYesterdaySalePrice
        );
    }

    private List<SalesDashboardResponse.ProductSalePrice> buildYesterdaySalePrice(LocalDate targetDate,
                                                                                   List<DispatchEntry> dispatchEntries,
                                                                                   Map<Long, ProductBagMapping> productById) {
        LocalDate yesterday = targetDate.minusDays(1);
        List<DispatchEntry> yesterdayEntries = dispatchEntries.stream()
                .filter(entry -> yesterday.equals(entry.dispatchDate()))
                .toList();
        if (yesterdayEntries.isEmpty()) {
            return List.of();
        }

        Set<Long> saudaResponseIds = yesterdayEntries.stream()
                .map(entry -> entry.dispatch().getProductSaudaResponseId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, ProductSaudaResponse> saudaResponseById = productSaudaResponseRepo.findAllById(saudaResponseIds).stream()
                .collect(Collectors.toMap(ProductSaudaResponse::getId, s -> s, (a, b) -> a));

        List<PurchaseOrderInformation> purchaseOrderInfos = purchaseOrderInformationRepo
                .findAllByProductSaudaResponseIdInAndDeletedFalse(saudaResponseIds);

        Map<String, DirectSaudaProduct> directSaudaProductBySaudaAndProduct = directSaudaProductRepo
                .findByPurchaseOrderInformationIdIn(purchaseOrderInfos)
                .stream()
                .collect(Collectors.toMap(
                        d -> d.getPurchaseOrderInformationId().getProductSaudaResponseId() + "_" + d.getProductId(),
                        d -> d,
                        (a, b) -> a
                ));

        Map<Long, PriceAccumulator> pricingByProduct = new HashMap<>();

        for (DispatchEntry entry : yesterdayEntries) {
            Long productId = entry.record().getProductId();
            ProductBagMapping product = productById.get(productId);
            if (product == null || product.getProduct() == null) {
                continue;
            }

            BigDecimal quantityBags = safe(entry.record().getQuantity());
            if (quantityBags.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            double bagWeight = (product.getBagWeight() == null || product.getBagWeight() <= 0) ? 1.0 : product.getBagWeight();
            BigDecimal quantityQuintal = quantityBags.multiply(BigDecimal.valueOf(bagWeight))
                    .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);

            PricePair pricePair = resolveSalePrice(
                    entry.dispatch().getProductSaudaResponseId(),
                    productId,
                    bagWeight,
                    directSaudaProductBySaudaAndProduct,
                    saudaResponseById
            );
            if (pricePair == null) {
                continue;
            }

            PriceAccumulator accumulator = pricingByProduct.computeIfAbsent(productId, k -> new PriceAccumulator());
            accumulator.totalSoldBags = accumulator.totalSoldBags.add(quantityBags);
            accumulator.totalSoldQuintal = accumulator.totalSoldQuintal.add(quantityQuintal);
            accumulator.totalAmountPerBag = accumulator.totalAmountPerBag.add(pricePair.perBag().multiply(quantityBags));
            accumulator.totalAmountPerQuintal = accumulator.totalAmountPerQuintal.add(pricePair.perQuintal().multiply(quantityQuintal));
        }

        List<SalesDashboardResponse.ProductSalePrice> response = new ArrayList<>();
        for (Map.Entry<Long, PriceAccumulator> entry : pricingByProduct.entrySet()) {
            ProductBagMapping product = productById.get(entry.getKey());
            if (product == null || product.getProduct() == null) {
                continue;
            }

            PriceAccumulator acc = entry.getValue();
            BigDecimal avgPerBag = acc.totalSoldBags.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : acc.totalAmountPerBag.divide(acc.totalSoldBags, SCALE, RoundingMode.HALF_UP);
            BigDecimal avgPerQuintal = acc.totalSoldQuintal.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : acc.totalAmountPerQuintal.divide(acc.totalSoldQuintal, SCALE, RoundingMode.HALF_UP);

            response.add(new SalesDashboardResponse.ProductSalePrice(
                    entry.getKey(),
                    product.getProduct().getProductName(),
                    product.getBagWeight() != null ? product.getBagWeight() : 0.0,
                    avgPerBag.doubleValue(),
                    avgPerQuintal.doubleValue(),
                    acc.totalSoldBags.doubleValue()
            ));
        }
        response.sort(Comparator.comparing(SalesDashboardResponse.ProductSalePrice::productName, String.CASE_INSENSITIVE_ORDER));
        return response;
    }

    private PricePair resolveSalePrice(Long saudaResponseId,
                                       Long productId,
                                       double bagWeight,
                                       Map<String, DirectSaudaProduct> directSaudaProductBySaudaAndProduct,
                                       Map<Long, ProductSaudaResponse> saudaResponseById) {
        if (saudaResponseId == null) {
            return null;
        }

        DirectSaudaProduct directSaudaProduct = directSaudaProductBySaudaAndProduct.get(saudaResponseId + "_" + productId);
        if (directSaudaProduct != null && directSaudaProduct.getUnitPricePerQuintal() != null) {
            String type = Objects.requireNonNullElse(directSaudaProduct.getType(), "QUINTAL");
            BigDecimal rawPrice = directSaudaProduct.getUnitPricePerQuintal();

            if ("BAG".equalsIgnoreCase(type)) {
                BigDecimal perBag = rawPrice;
                BigDecimal perQuintal = rawPrice.multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(bagWeight), SCALE, RoundingMode.HALF_UP);
                return new PricePair(perBag, perQuintal);
            }

            BigDecimal perQuintal = rawPrice;
            BigDecimal perBag = rawPrice.multiply(BigDecimal.valueOf(bagWeight))
                    .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);
            return new PricePair(perBag, perQuintal);
        }

        ProductSaudaResponse saudaResponse = saudaResponseById.get(saudaResponseId);
        if (saudaResponse != null && saudaResponse.getLatestResponsePrice() != null) {
            BigDecimal perQuintal = saudaResponse.getLatestResponsePrice();
            BigDecimal perBag = perQuintal.multiply(BigDecimal.valueOf(bagWeight))
                    .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);
            return new PricePair(perBag, perQuintal);
        }

        return null;
    }

    private List<SalesDashboardResponse.ProductStockSale> pickSoldHighlights(List<SalesDashboardResponse.ProductStockSale> products) {
        List<SalesDashboardResponse.ProductStockSale> focused = products.stream()
                .filter(p -> isSoldFocusedProduct(p.productName()))
                .toList();
        if (!focused.isEmpty()) {
            return focused;
        }

        // Fallback for mills with different product naming.
        return products.stream()
                .sorted(Comparator.comparing(SalesDashboardResponse.ProductStockSale::soldBags).reversed())
                .limit(2)
                .toList();
    }

    private List<SalesDashboardResponse.ProductPaddaPrice> pickPaddaHighlights(List<SalesDashboardResponse.ProductPaddaPrice> prices) {
        List<SalesDashboardResponse.ProductPaddaPrice> focused = prices.stream()
                .filter(p -> isPaddaFocusedProduct(p.productName()))
                .toList();
        if (!focused.isEmpty()) {
            return focused;
        }

        // Fallback for mills where padda focus products are named differently.
        return prices.stream()
                .sorted(Comparator.comparing(SalesDashboardResponse.ProductPaddaPrice::todayPricePerQuintal).reversed())
                .limit(2)
                .toList();
    }

    private BigDecimal averageWindow(Map<LocalDate, BigDecimal> dayQty,
                                     LocalDate endDate,
                                     int windowDays,
                                     int startOffset) {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = startOffset; i < startOffset + windowDays; i++) {
            LocalDate day = endDate.minusDays(i);
            sum = sum.add(dayQty.getOrDefault(day, BigDecimal.ZERO));
        }
        return sum.divide(BigDecimal.valueOf(windowDays), SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal movingAverage(Map<LocalDate, BigDecimal> dayPrices,
                                     LocalDate endDate,
                                     int windowDays) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (int i = 0; i < windowDays; i++) {
            BigDecimal price = dayPrices.get(endDate.minusDays(i));
            if (price != null) {
                sum = sum.add(price);
                count++;
            }
        }

        if (count == 0) {
            return BigDecimal.ZERO;
        }

        return sum.divide(BigDecimal.valueOf(count), SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal convertBagsToDisplayUnit(BigDecimal bags, double bagWeightKg, String productName) {
        if (bags == null) {
            return BigDecimal.ZERO;
        }
        if (isBran(productName)) {
            return bags.multiply(BigDecimal.valueOf(bagWeightKg))
                    .divide(BigDecimal.valueOf(1000), SCALE, RoundingMode.HALF_UP);
        }
        return bags;
    }

    private String determineUnit(String productName) {
        if (isBran(productName)) {
            return "tons";
        }
        if (isMaida(productName)) {
            return "packets";
        }
        return "bags";
    }

    private boolean isSoldFocusedProduct(String productName) {
        return isMaidaBlue(productName) || isMaidaGreen(productName);
    }

    private boolean isPaddaFocusedProduct(String productName) {
        return isMaidaBlue(productName) || isBran37Kg(productName);
    }

    private boolean isMaidaBlue(String productName) {
        return productName != null && productName.toLowerCase(Locale.ROOT).contains("maida blue");
    }

    private boolean isMaidaGreen(String productName) {
        return productName != null && productName.toLowerCase(Locale.ROOT).contains("maida green");
    }

    private boolean isBran37Kg(String productName) {
        if (productName == null) {
            return false;
        }

        String normalized = productName.toLowerCase(Locale.ROOT);
        return normalized.contains("bran") && normalized.contains("37");
    }

    private boolean isMaida(String productName) {
        return productName != null && productName.toLowerCase(Locale.ROOT).contains("maida");
    }

    private boolean isBran(String productName) {
        return productName != null && productName.toLowerCase(Locale.ROOT).contains("bran");
    }

    private boolean isAfter(LocalDateTime a, LocalDateTime b) {
        if (a == null) {
            return false;
        }
        if (b == null) {
            return true;
        }
        return a.isAfter(b);
    }

    private BigDecimal safe(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }

    private record DispatchContext(
            List<DispatchDelivery> dispatchDeliveries,
            Map<LocalDate, Map<Long, BigDecimal>> dailyProductQuantityBags,
            List<DispatchEntry> dispatchEntries
    ) {
    }

    private record DispatchEntry(
            DispatchDelivery dispatch,
            DispatchProductsRecord record,
            LocalDate dispatchDate
    ) {
    }

    private record TimedValue(
            LocalDateTime time,
            BigDecimal value
    ) {
    }

    private record PricePair(
            BigDecimal perBag,
            BigDecimal perQuintal
    ) {
    }

    private static final class PriceAccumulator {
        private BigDecimal totalSoldBags = BigDecimal.ZERO;
        private BigDecimal totalSoldQuintal = BigDecimal.ZERO;
        private BigDecimal totalAmountPerBag = BigDecimal.ZERO;
        private BigDecimal totalAmountPerQuintal = BigDecimal.ZERO;
    }
}


