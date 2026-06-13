/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryRequestDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryStockReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryStockReportEntryDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryWithMonthlyConsumptionDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryWithStockReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.MonthlyConsumptionReportEntryDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.Category;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.InventoryProduct;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.InventoryProductSpec;
import com.upheadmanagment.millmitra.dto.request_response.production.ConsumptionReport;
import com.upheadmanagment.millmitra.entity.inventory.Inventory;
import com.upheadmanagment.millmitra.entity.inventory.InventoryStockReport;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.repository.inventory.InventoryRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventoryStockReportRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InventoryService extends BaseService {

    @Autowired
    private InventoryRepo inventoryRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private InventoryStockReportRepo inventoryStockReportRepo;

    /**
     * Retrieves inventory information grouped by category and product name.
     * Supports multi-language retrieval of category and product names.
     *
     * @param millId optional mill ID filter; if null, sums stock across all user mills
     * @return List of categories with products and their specifications.
     */
    @SneakyThrows
    public List<Category> getInventoryInformationForProduction(Long millId) {
        List<Long> mills = resolveMills(millId);
        String millJson = objectMapper.writeValueAsString(mills);
        List<Inventory> inventories = inventoryRepo.findAllByDeletedFalse();

        Map<String, Map<String, List<Inventory>>> groupedData = inventories.stream().filter(inventory -> inventory.getCategory().trim().equalsIgnoreCase("Bag"))
                .collect(Collectors.groupingBy(Inventory::getCategory, Collectors.groupingBy(Inventory::getName)));

        return buildCategoriesWise(millJson, groupedData);
    }


    private List<Category> buildCategoriesWise(String millJson, Map<String, Map<String, List<Inventory>>> groupedData) throws JsonProcessingException {
        List<Long> millIds = objectMapper.readValue(millJson, new TypeReference<List<Long>>() {});

        return groupedData.values().stream().map(stringListMap -> {
            Inventory sampleInventory = stringListMap.values().stream().flatMap(List::stream).findFirst().orElse(null);
            if (sampleInventory == null) return null;

            String categoryName = LanguageDetect.getFieldValue(sampleInventory, "category");

            List<InventoryProduct> products = stringListMap.values().stream().map(inventoryList -> {
                Inventory sampleProduct = inventoryList.get(0);
                String productName = LanguageDetect.getFieldValue(sampleProduct, "name");

                List<InventoryProductSpec> productSpecs = inventoryList.stream()
                        .map(inventory -> {
                            // Aggregate stock from all mills
                            BigDecimal closingStock = BigDecimal.ZERO;
                            for (Long millId : millIds) {
                                InventoryStockReport lastInventoryStock = inventoryStockReportRepo.findLastInventoryStock(inventory.getId(), millId)
                                        .orElse(InventoryStockReport.builder().build());
                                closingStock = closingStock.add(computeClosingStockFromEntity(lastInventoryStock));
                            }

                            return new InventoryProductSpec(
                                    LanguageDetect.getFieldValue(inventory, "productSpecs"),
                                    inventory.getStockKeepingUnit(),
                                    inventory.getQuantityType(),
                                    Objects.requireNonNullElse(LanguageDetect.getListFieldValue(inventory, "make"), List.of()),
                                    closingStock
                            );
                        })
                        .collect(Collectors.toList());

                return new InventoryProduct(productName, productSpecs);
            }).collect(Collectors.toList());

            return new Category(categoryName, products);
        }).collect(Collectors.toList());
    }

    /**
     * Retrieves inventory information grouped by category and product name.
     * Supports multi-language retrieval of category and product names.
     *
     * @param millId optional mill ID filter; if null, sums stock across all user mills
     * @return List of categories with products and their specifications.
     */
    public List<Category> getInventoryInformation(Long millId) throws JsonProcessingException {
        List<Long> mills = resolveMills(millId);
        String millJson = objectMapper.writeValueAsString(mills);
        List<Inventory> inventories = inventoryRepo.findAllByDeletedFalse();

        Map<String, Map<String, List<Inventory>>> groupedData = inventories.stream()
                .collect(Collectors.groupingBy(Inventory::getCategory, Collectors.groupingBy(Inventory::getName)));

        return buildCategoriesWise(millJson, groupedData);
    }

    /**
     * Retrieves inventory stock report information.
     *
     * @return List of inventory stock report DTOs.
     */
    @SneakyThrows
    public List<Map<String, InventoryStockReportDTO>> getInventoryStockReport(
            LocalDateTime fromDate,
            LocalDateTime toDate,
            String productSku,
            List<Long> millIds
    ) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now().withHour(0).withMinute(0).withSecond(0));
        if (toDate != null) {
            toDate = toDate.withHour(23).withMinute(59).withSecond(59);
        } else {
            toDate = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        }

        if (Objects.isNull(millIds) || millIds.isEmpty()) {
            millIds = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        }

        LocalDate rangeStart = fromDate.toLocalDate();
        LocalDate rangeEnd = toDate.toLocalDate();
        List<Long> resolvedMillIds = millIds;
        LocalDateTime fetchFrom = rangeStart.minusDays(1).atStartOfDay();

        List<InventoryStockReport> reports;
        if (StringUtils.hasLength(productSku)) {
            reports = inventoryStockReportRepo
                    .findAllByMillIdsAndDeletedFalseAndCreatedAtBetweenAndStockKeepingUnit(fetchFrom, toDate, productSku, millIds);
        } else {
            reports = inventoryStockReportRepo
                    .findAllByMillIdsAndDeletedFalseAndCreatedAtBetween(fetchFrom, toDate, millIds);
        }

        Map<Long, Map<LocalDate, List<InventoryStockReport>>> byInventoryAndDate = reports.stream()
                .collect(Collectors.groupingBy(
                        report -> report.getInventory().getId(),
                        Collectors.groupingBy(report -> report.getCreatedAt().toLocalDate())
                ));

        List<Map<String, InventoryStockReportDTO>> result = new ArrayList<>();

        for (Map.Entry<Long, Map<LocalDate, List<InventoryStockReport>>> invEntry : byInventoryAndDate.entrySet()) {
            Inventory inventory = invEntry.getValue().values().iterator().next().get(0).getInventory();
            Map<LocalDate, InventoryStockReportEntryDTO> recordsByDate = invEntry.getValue().entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> aggregateStockReportEntry(e.getValue())));

            List<InventoryStockReportEntryDTO> dailyEntries = fillDailyStockGaps(
                    recordsByDate, rangeStart, rangeEnd, invEntry.getKey(), resolvedMillIds);

            for (InventoryStockReportEntryDTO entry : dailyEntries) {
                result.add(Map.of("inventory", toInventoryStockReportDto(entry, inventory)));
            }
        }

        if (StringUtils.hasLength(productSku) && byInventoryAndDate.isEmpty()) {
            inventoryRepo.findByStockKeepingUnit(productSku).ifPresent(inventory -> {
                List<InventoryStockReportEntryDTO> dailyEntries = fillDailyStockGaps(
                        Map.of(), rangeStart, rangeEnd, inventory.getId(), resolvedMillIds);
                for (InventoryStockReportEntryDTO entry : dailyEntries) {
                    result.add(Map.of("inventory", toInventoryStockReportDto(entry, inventory)));
                }
            });
        }

        result.sort(Comparator
                .comparing((Map<String, InventoryStockReportDTO> m) -> m.get("inventory").getInventory().getId())
                .thenComparing(m -> m.get("inventory").getCreatedAt()));

        return result;
    }

    /**
     * Retrieves inventory items with their daily stock reports aggregated across mills
     * for the given date range, optionally filtered by category and search term.
     *
     * @param fromDate start of the report window (defaults to today 00:00:00)
     * @param toDate   end of the report window (defaults to today 23:59:59)
     * @param millIds  mills to include; defaults to the caller's connected mills
     * @param category optional category filter (English or Hindi)
     * @param search   optional search term matched against name, category, specs and SKU
     * @return one entry per inventory with {@code inventory} details and {@code stockReport} per day
     */
    @SneakyThrows
    public List<InventoryWithStockReportDTO> inventoryStockReport(
            LocalDateTime fromDate,
            LocalDateTime toDate,
            List<Long> millIds,
            String category,
            String search
    ) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDateTime.now().withHour(0).withMinute(0).withSecond(0));
        if (toDate != null) {
            toDate = toDate.withHour(23).withMinute(59).withSecond(59);
        } else {
            toDate = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        }

        if (Objects.isNull(millIds) || millIds.isEmpty()) {
            millIds = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        }

        List<Inventory> inventories;
        if (StringUtils.hasLength(search)) {
            inventories = inventoryRepo.collectAllBySearching(search);
        } else {
            inventories = inventoryRepo.findAllByDeletedFalse();
        }

        if (StringUtils.hasLength(category)) {
            String categoryFilter = category.trim();
            inventories = inventories.stream()
                    .filter(inv ->
                            categoryFilter.equalsIgnoreCase(Objects.requireNonNullElse(inv.getCategory(), "").trim())
                                    || categoryFilter.equalsIgnoreCase(Objects.requireNonNullElse(inv.getCategoryHindi(), "").trim())
                    )
                    .toList();
        }

        LocalDateTime fetchFrom = fromDate.toLocalDate().minusDays(1).atStartOfDay();
        List<InventoryStockReport> reports = inventoryStockReportRepo
                .findAllByMillIdsAndDeletedFalseAndCreatedAtBetween(fetchFrom, toDate, millIds);

        Set<Long> inventoryIds = inventories.stream().map(Inventory::getId).collect(Collectors.toSet());
        Map<Long, List<InventoryStockReport>> reportsByInventory = reports.stream()
                .filter(report -> inventoryIds.contains(report.getInventory().getId()))
                .collect(Collectors.groupingBy(report -> report.getInventory().getId()));

        LocalDateTime finalToDate = toDate;
        LocalDateTime finalFromDate = fromDate;
        List<Long> finalMillIds = millIds;
        return inventories.stream()
                .map(inventory -> {
                    List<InventoryStockReport> inventoryReports =
                            reportsByInventory.getOrDefault(inventory.getId(), List.of());

                    Map<LocalDate, InventoryStockReportEntryDTO> recordsByDate = inventoryReports.stream()
                            .collect(Collectors.groupingBy(
                                    report -> report.getCreatedAt().toLocalDate(),
                                    Collectors.collectingAndThen(Collectors.toList(), this::aggregateStockReportEntry)
                            ));

                    List<InventoryStockReportEntryDTO> stockReport = fillDailyStockGaps(
                            recordsByDate,
                            finalFromDate.toLocalDate(),
                            finalToDate.toLocalDate(),
                            inventory.getId(),
                            finalMillIds
                    );

                    return InventoryWithStockReportDTO.builder()
                            .inventory(buildInventoryDto(inventory, finalMillIds))
                            .stockReport(stockReport)
                            .build();
                })
                .toList();
    }

    private InventoryDTO buildInventoryDto(Inventory inventory, List<Long> millIds) {
        InventoryDTO inventoryDTO = mapFromInventoryEntity(inventory);
        inventoryDTO.setCategory(LanguageDetect.getFieldValue(inventory, "category"));
        inventoryDTO.setName(LanguageDetect.getFieldValue(inventory, "name"));
        inventoryDTO.setProductSpecs(LanguageDetect.getFieldValue(inventory, "productSpecs"));
        inventoryDTO.setMake(Objects.requireNonNullElse(LanguageDetect.getListFieldValue(inventory, "make"), List.of()));

        BigDecimal closingStock = BigDecimal.ZERO;
        for (Long millId : millIds) {
            InventoryStockReport lastReport = inventoryStockReportRepo
                    .findLastInventoryStock(inventory.getId(), millId)
                    .orElse(InventoryStockReport.builder().build());
            closingStock = closingStock.add(computeClosingStockFromEntity(lastReport));
        }
        inventoryDTO.setStockQuantity(closingStock);
        return inventoryDTO;
    }

    private InventoryStockReportEntryDTO aggregateStockReportEntry(List<InventoryStockReport> reportList) {
        InventoryStockReport first = reportList.get(0);

        InventoryStockReportEntryDTO entry = new InventoryStockReportEntryDTO();
        entry.setId(first.getId());
        entry.setCreatedAt(first.getCreatedAt());
        entry.setUpdatedAt(first.getUpdatedAt());
        entry.setCreatedBy(first.getCreatedBy());
        entry.setUpdatedBy(first.getUpdatedBy());
        entry.setAssociatedMillIds(reportList.stream()
                .map(InventoryStockReport::getMillId)
                .filter(Objects::nonNull)
                .distinct()
                .toList());

        BigDecimal totalOpeningStock = BigDecimal.ZERO;
        BigDecimal totalReceivedStock = BigDecimal.ZERO;
        BigDecimal totalIssuedStock = BigDecimal.ZERO;
        BigDecimal totalPaltiStock = BigDecimal.ZERO;
        BigDecimal totalProductionStock = BigDecimal.ZERO;
        BigDecimal totalUnusedStock = BigDecimal.ZERO;
        BigDecimal totalShortageStock = BigDecimal.ZERO;
        BigDecimal totalExcessStock = BigDecimal.ZERO;

        for (InventoryStockReport report : reportList) {
            totalOpeningStock = totalOpeningStock.add(Objects.requireNonNullElse(report.getOpeningStock(), BigDecimal.ZERO));
            totalReceivedStock = totalReceivedStock.add(Objects.requireNonNullElse(report.getReceivedStock(), BigDecimal.ZERO));
            totalIssuedStock = totalIssuedStock.add(Objects.requireNonNullElse(report.getIssuedStock(), BigDecimal.ZERO));
            totalPaltiStock = totalPaltiStock.add(Objects.requireNonNullElse(report.getPaltiStock(), BigDecimal.ZERO));
            totalProductionStock = totalProductionStock.add(Objects.requireNonNullElse(report.getProductionStock(), BigDecimal.ZERO));
            totalUnusedStock = totalUnusedStock.add(Objects.requireNonNullElse(report.getUnusedStock(), BigDecimal.ZERO));
            totalShortageStock = totalShortageStock.add(Objects.requireNonNullElse(report.getShortageStock(), BigDecimal.ZERO));
            totalExcessStock = totalExcessStock.add(Objects.requireNonNullElse(report.getExcessStock(), BigDecimal.ZERO));
        }

        entry.setOpeningStock(totalOpeningStock);
        entry.setReceivedStock(totalReceivedStock);
        entry.setIssuedStock(totalIssuedStock);
        entry.setPaltiStock(totalPaltiStock);
        entry.setProductionStock(totalProductionStock);
        entry.setUnusedStock(totalUnusedStock);
        entry.setShortageStock(totalShortageStock);
        entry.setExcessStock(totalExcessStock);

        return entry;
    }

    /**
     * Builds a complete daily stock series for the date range, carrying forward the last known
     * closing stock on days that have no database record.
     */
    private List<InventoryStockReportEntryDTO> fillDailyStockGaps(
            Map<LocalDate, InventoryStockReportEntryDTO> recordsByDate,
            LocalDate fromDate,
            LocalDate toDate,
            Long inventoryId,
            List<Long> millIds
    ) {
        List<InventoryStockReportEntryDTO> result = new ArrayList<>();
        BigDecimal previousClosing = getClosingStockBeforeDate(
                inventoryId, millIds, fromDate.atStartOfDay(), recordsByDate);

        for (LocalDate current = fromDate; !current.isAfter(toDate); current = current.plusDays(1)) {
            InventoryStockReportEntryDTO entry = recordsByDate.get(current);
            if (entry != null) {
                result.add(entry);
                previousClosing = computeClosingStock(entry);
            } else {
                result.add(buildCarriedForwardEntry(current, previousClosing, millIds));
            }
        }
        return result;
    }

    private InventoryStockReportEntryDTO buildCarriedForwardEntry(
            LocalDate date,
            BigDecimal closingStock,
            List<Long> millIds
    ) {
        InventoryStockReportEntryDTO entry = new InventoryStockReportEntryDTO();
        LocalDateTime dateTime = date.atStartOfDay();
        entry.setCreatedAt(dateTime);
        entry.setUpdatedAt(dateTime);
        entry.setOpeningStock(closingStock);
        entry.setReceivedStock(BigDecimal.ZERO);
        entry.setIssuedStock(BigDecimal.ZERO);
        entry.setPaltiStock(BigDecimal.ZERO);
        entry.setProductionStock(BigDecimal.ZERO);
        entry.setUnusedStock(BigDecimal.ZERO);
        entry.setShortageStock(BigDecimal.ZERO);
        entry.setExcessStock(BigDecimal.ZERO);
        entry.setAssociatedMillIds(millIds);
        return entry;
    }

    /**
     * Resolves closing stock immediately before {@code before} using already-fetched {@code recordsByDate}
     * when possible, avoiding per-mill JPA lookups.
     */
    private BigDecimal getClosingStockBeforeDate(
            Long inventoryId,
            List<Long> millIds,
            LocalDateTime before,
            Map<LocalDate, InventoryStockReportEntryDTO> recordsByDate
    ) {
        LocalDate beforeDate = before.toLocalDate();

        InventoryStockReportEntryDTO previousDayEntry = recordsByDate.get(beforeDate.minusDays(1));
        if (previousDayEntry != null) {
            return computeClosingStock(previousDayEntry);
        }

        Optional<LocalDate> latestPriorDate = recordsByDate.keySet().stream()
                .filter(date -> date.isBefore(beforeDate))
                .max(Comparator.naturalOrder());
        if (latestPriorDate.isPresent()) {
            return computeClosingStock(recordsByDate.get(latestPriorDate.get()));
        }

        BigDecimal totalClosing = BigDecimal.ZERO;
        for (Long millId : millIds) {
            InventoryStockReport report = inventoryStockReportRepo
                    .findLastInventoryStockBefore(inventoryId, millId, before)
                    .orElse(InventoryStockReport.builder().build());
            totalClosing = totalClosing.add(computeClosingStockFromEntity(report));
        }
        return totalClosing;
    }

    /**
     * closingStock = openingStock + receivedStock - issuedStock - paltiStock - productionStock
     *              + unusedStock - shortageStock + excessStock
     */
    private BigDecimal computeClosingStock(
            BigDecimal openingStock,
            BigDecimal receivedStock,
            BigDecimal issuedStock,
            BigDecimal paltiStock,
            BigDecimal productionStock,
            BigDecimal unusedStock,
            BigDecimal shortageStock,
            BigDecimal excessStock
    ) {
        return Objects.requireNonNullElse(openingStock, BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(receivedStock, BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(issuedStock, BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(paltiStock, BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(productionStock, BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(unusedStock, BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(shortageStock, BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(excessStock, BigDecimal.ZERO));
    }

    private BigDecimal computeClosingStock(InventoryStockReportEntryDTO entry) {
        return computeClosingStock(
                entry.getOpeningStock(),
                entry.getReceivedStock(),
                entry.getIssuedStock(),
                entry.getPaltiStock(),
                entry.getProductionStock(),
                entry.getUnusedStock(),
                entry.getShortageStock(),
                entry.getExcessStock()
        );
    }

    private BigDecimal computeClosingStockFromEntity(InventoryStockReport report) {
        return computeClosingStock(
                report.getOpeningStock(),
                report.getReceivedStock(),
                report.getIssuedStock(),
                report.getPaltiStock(),
                report.getProductionStock(),
                report.getUnusedStock(),
                report.getShortageStock(),
                report.getExcessStock()
        );
    }

    private InventoryStockReportDTO toInventoryStockReportDto(InventoryStockReportEntryDTO entry, Inventory inventory) {
        InventoryStockReportDTO dto = new InventoryStockReportDTO();
        dto.setId(entry.getId());
        dto.setCreatedAt(entry.getCreatedAt());
        dto.setUpdatedAt(entry.getUpdatedAt());
        dto.setCreatedBy(entry.getCreatedBy());
        dto.setUpdatedBy(entry.getUpdatedBy());
        dto.setAssociatedMillIds(entry.getAssociatedMillIds());
        dto.setInventory(modelMapper.map(inventory, InventoryDTO.class));
        dto.setInventoryId(inventory.getId());
        dto.setMillIds(entry.getAssociatedMillIds());
        dto.setOpeningStock(entry.getOpeningStock());
        dto.setReceivedStock(entry.getReceivedStock());
        dto.setIssuedStock(entry.getIssuedStock());
        dto.setPaltiStock(entry.getPaltiStock());
        dto.setProductionStock(entry.getProductionStock());
        dto.setUnusedStock(entry.getUnusedStock());
        dto.setShortageStock(entry.getShortageStock());
        dto.setExcessStock(entry.getExcessStock());
        return dto;
    }

    /**
     * Retrieves inventory stock report information in Monthly bases.
     *
     * @return List of Map with month and inventory stock report DTOs.
     */
    @SneakyThrows
    public List<Map<String, JsonNode>> getInventoryMonthlyConsumptionReport(
            LocalDate fromDate,
            LocalDate toDate,
            String productSku,
            List<Long> millIds
    ) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDate.now()).with(TemporalAdjusters.firstDayOfMonth());
        toDate = Objects.requireNonNullElse(toDate, LocalDate.now()).with(TemporalAdjusters.lastDayOfMonth());

        List<Map<String, JsonNode>> monthlyReports = new ArrayList<>();

        LocalDate start = fromDate.with(TemporalAdjusters.firstDayOfMonth());
        LocalDate end = toDate.with(TemporalAdjusters.lastDayOfMonth());

        if (Objects.isNull(millIds) || millIds.isEmpty()) {
            millIds = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        }

        while (!start.isAfter(end)) {
            LocalDateTime startDateTime = start.atStartOfDay();
            LocalDateTime endDateTime = start.with(TemporalAdjusters.lastDayOfMonth()).atTime(LocalTime.MAX);

            Inventory inventory = inventoryRepo.findByStockKeepingUnit(productSku)
                    .orElse(null);
            List<InventoryStockReport> reports = inventoryStockReportRepo.findAllByMillIdsAndDeletedFalseAndCreatedAtBetweenAndStockKeepingUnit(
                    startDateTime, endDateTime, productSku, millIds
            );

            ConsumptionReport monthlyTotal = reports.stream()
                    .map(super::mapFromInventoryStockReportEntityToConsumptionReport)
                    .reduce(new ConsumptionReport(), (acc, item) -> {
                        acc.add(item);
                        return acc;
                    });

            if (Objects.isNull(monthlyTotal.getInventory()))
                monthlyTotal.setInventory(super.mapFromInventoryEntity(inventory));

            String monthKey = start.getMonth().toString() + "-" + start.getYear();
            Map<String, JsonNode> response = new HashMap<>();
            response.put("month", objectMapper.valueToTree(monthKey));
            response.put("information", objectMapper.valueToTree(monthlyTotal));
//            monthlyReports.add(Map.of("month", monthKey, "information", monthlyTotal));
            monthlyReports.add(response);
            start = start.plusMonths(1).with(TemporalAdjusters.firstDayOfMonth());
        }
        return monthlyReports;
    }

    /**
     * Retrieves inventory items with monthly consumption reports for the given date range,
     * optionally filtered by category and search. Missing months carry forward the previous
     * month's closing stock with zero movement.
     *
     * @param fromDate start month (normalized to first day of month)
     * @param toDate   end month (normalized to last day of month)
     * @param millIds  mills to include; defaults to the caller's connected mills
     * @param category optional category filter (English or Hindi)
     * @param search   optional search term matched against name, category, specs and SKU
     * @return one entry per inventory with {@code inventory} details and {@code monthlyReport} per month
     */
    public List<InventoryWithMonthlyConsumptionDTO> inventoryMonthlyConsumptionReport(
            LocalDate fromDate,
            LocalDate toDate,
            List<Long> millIds,
            String category,
            String search
    ) {
        fromDate = Objects.requireNonNullElse(fromDate, LocalDate.now()).with(TemporalAdjusters.firstDayOfMonth());
        toDate = Objects.requireNonNullElse(toDate, LocalDate.now()).with(TemporalAdjusters.lastDayOfMonth());

        YearMonth rangeStart = YearMonth.from(fromDate);
        YearMonth rangeEnd = YearMonth.from(toDate);

        if (Objects.isNull(millIds) || millIds.isEmpty()) {
            millIds = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        }

        List<Inventory> inventories;
        if (StringUtils.hasLength(search)) {
            inventories = inventoryRepo.collectAllBySearching(search);
        } else {
            inventories = inventoryRepo.findAllByDeletedFalse();
        }

        if (StringUtils.hasLength(category)) {
            String categoryFilter = category.trim();
            inventories = inventories.stream()
                    .filter(inv ->
                            categoryFilter.equalsIgnoreCase(Objects.requireNonNullElse(inv.getCategory(), "").trim())
                                    || categoryFilter.equalsIgnoreCase(Objects.requireNonNullElse(inv.getCategoryHindi(), "").trim())
                    )
                    .toList();
        }

        LocalDateTime fetchFrom = rangeStart.minusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime fetchTo = rangeEnd.atEndOfMonth().atTime(LocalTime.MAX);
        List<Long> resolvedMillIds = millIds;

        List<InventoryStockReport> reports = inventoryStockReportRepo
                .findAllByMillIdsAndDeletedFalseAndCreatedAtBetween(fetchFrom, fetchTo, millIds);

        Set<Long> inventoryIds = inventories.stream().map(Inventory::getId).collect(Collectors.toSet());
        Map<Long, List<InventoryStockReport>> reportsByInventory = reports.stream()
                .filter(report -> inventoryIds.contains(report.getInventory().getId()))
                .collect(Collectors.groupingBy(report -> report.getInventory().getId()));

        return inventories.stream()
                .map(inventory -> {
                    List<InventoryStockReport> inventoryReports =
                            reportsByInventory.getOrDefault(inventory.getId(), List.of());

                    Map<YearMonth, List<InventoryStockReport>> groupedByMonth = inventoryReports.stream()
                            .collect(Collectors.groupingBy(report -> YearMonth.from(report.getCreatedAt().toLocalDate())));

                    Map<YearMonth, MonthlyConsumptionReportEntryDTO> recordsByMonth = new HashMap<>();
                    groupedByMonth.forEach((yearMonth, monthReports) ->
                            recordsByMonth.put(yearMonth, aggregateMonthlyConsumption(monthReports, yearMonth))
                    );

                    List<MonthlyConsumptionReportEntryDTO> monthlyReport = fillMonthlyConsumptionGaps(
                            recordsByMonth, rangeStart, rangeEnd, inventory.getId(), resolvedMillIds);

                    return InventoryWithMonthlyConsumptionDTO.builder()
                            .inventory(buildInventoryDto(inventory, resolvedMillIds))
                            .monthlyReport(monthlyReport)
                            .build();
                })
                .toList();
    }

    private MonthlyConsumptionReportEntryDTO aggregateMonthlyConsumption(
            List<InventoryStockReport> reportList,
            YearMonth yearMonth
    ) {
        ConsumptionReport monthlyTotal = reportList.stream()
                .map(super::mapFromInventoryStockReportEntityToConsumptionReport)
                .reduce(new ConsumptionReport(), (acc, item) -> {
                    acc.add(item);
                    return acc;
                });

        return MonthlyConsumptionReportEntryDTO.builder()
                .month(formatMonthKey(yearMonth))
                .millIds(monthlyTotal.getMillIds())
                .openingStock(monthlyTotal.getOpeningStock())
                .receivedStock(monthlyTotal.getReceivedStock())
                .issuedStock(monthlyTotal.getIssuedStock())
                .paltiStock(monthlyTotal.getPaltiStock())
                .productionStock(monthlyTotal.getProductionStock())
                .unusedStock(monthlyTotal.getUnusedStock())
                .shortageStock(monthlyTotal.getShortageStock())
                .excessStock(monthlyTotal.getExcessStock())
                .closingStock(computeClosingStock(
                        monthlyTotal.getOpeningStock(),
                        monthlyTotal.getReceivedStock(),
                        monthlyTotal.getIssuedStock(),
                        monthlyTotal.getPaltiStock(),
                        monthlyTotal.getProductionStock(),
                        monthlyTotal.getUnusedStock(),
                        monthlyTotal.getShortageStock(),
                        monthlyTotal.getExcessStock()
                ))
                .build();
    }

    private List<MonthlyConsumptionReportEntryDTO> fillMonthlyConsumptionGaps(
            Map<YearMonth, MonthlyConsumptionReportEntryDTO> recordsByMonth,
            YearMonth fromMonth,
            YearMonth toMonth,
            Long inventoryId,
            List<Long> millIds
    ) {
        List<MonthlyConsumptionReportEntryDTO> result = new ArrayList<>();
        BigDecimal previousClosing = getClosingStockBeforeMonth(inventoryId, millIds, fromMonth, recordsByMonth);

        for (YearMonth current = fromMonth; !current.isAfter(toMonth); current = current.plusMonths(1)) {
            MonthlyConsumptionReportEntryDTO entry = recordsByMonth.get(current);
            if (entry != null) {
                result.add(entry);
                previousClosing = resolveMonthlyClosingStock(entry);
            } else {
                result.add(buildCarriedForwardMonthEntry(current, previousClosing, millIds));
            }
        }
        return result;
    }

    private MonthlyConsumptionReportEntryDTO buildCarriedForwardMonthEntry(
            YearMonth yearMonth,
            BigDecimal closingStock,
            List<Long> millIds
    ) {
        return MonthlyConsumptionReportEntryDTO.builder()
                .month(formatMonthKey(yearMonth))
                .millIds(millIds)
                .openingStock(closingStock)
                .receivedStock(BigDecimal.ZERO)
                .issuedStock(BigDecimal.ZERO)
                .paltiStock(BigDecimal.ZERO)
                .productionStock(BigDecimal.ZERO)
                .unusedStock(BigDecimal.ZERO)
                .shortageStock(BigDecimal.ZERO)
                .excessStock(BigDecimal.ZERO)
                .closingStock(closingStock)
                .build();
    }

    private BigDecimal getClosingStockBeforeMonth(
            Long inventoryId,
            List<Long> millIds,
            YearMonth beforeMonth,
            Map<YearMonth, MonthlyConsumptionReportEntryDTO> recordsByMonth
    ) {
        MonthlyConsumptionReportEntryDTO previousMonthEntry = recordsByMonth.get(beforeMonth.minusMonths(1));
        if (previousMonthEntry != null) {
            return resolveMonthlyClosingStock(previousMonthEntry);
        }

        Optional<YearMonth> latestPriorMonth = recordsByMonth.keySet().stream()
                .filter(month -> month.isBefore(beforeMonth))
                .max(Comparator.naturalOrder());
        if (latestPriorMonth.isPresent()) {
            return resolveMonthlyClosingStock(recordsByMonth.get(latestPriorMonth.get()));
        }

        return getClosingStockBeforeDate(
                inventoryId, millIds, beforeMonth.atDay(1).atStartOfDay(), Map.of());
    }

    private BigDecimal resolveMonthlyClosingStock(MonthlyConsumptionReportEntryDTO entry) {
        return computeClosingStock(
                entry.getOpeningStock(),
                entry.getReceivedStock(),
                entry.getIssuedStock(),
                entry.getPaltiStock(),
                entry.getProductionStock(),
                entry.getUnusedStock(),
                entry.getShortageStock(),
                entry.getExcessStock()
        );
    }

    private String formatMonthKey(YearMonth yearMonth) {
        return yearMonth.getMonth().toString() + "-" + yearMonth.getYear();
    }

    /**
     * Updates inventory stock report information.
     * When {@code id} is present, updates the existing row in place.
     * When {@code id} is null, creates (or upserts) a daily stock row on {@code createdAt}
     * and recascades opening stock for all later persisted rows for the same inventory and mill.
     *
     * @param inventoryStockReports List of inventory stock report DTOs.
     * @return List of updated inventory stock report DTOs.
     */
    @Transactional
    public List<InventoryStockReportDTO> updateInventoryStockReport(List<InventoryStockReportDTO> inventoryStockReports) {
        List<InventoryStockReportDTO> response = new ArrayList<>();

        List<Long> ids = inventoryStockReports.stream()
                .map(InventoryStockReportDTO::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, InventoryStockReport> existingReports = ids.isEmpty()
                ? Map.of()
                : inventoryStockReportRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(InventoryStockReport::getId, Function.identity()));

        for (InventoryStockReportDTO dto : inventoryStockReports) {
            if (dto.getId() != null) {
                InventoryStockReport entity = existingReports.get(dto.getId());
                if (entity != null) {
                    applyUpdates(dto, entity);
                    inventoryStockReportRepo.save(entity);
                    response.add(mapFromInventoryStockReportEntity(entity));
                } else {
                    log.info("InventoryStockReport not found for ID: {}", dto.getId());
                }
            } else {
                createStockReportOnDate(dto).forEach(entity ->
                        response.add(mapFromInventoryStockReportEntity(entity)));
            }
        }

        return response;
    }

    /**
     * Creates or updates a daily stock report on {@code createdAt} for each target mill,
     * then recascades opening stock for subsequent persisted rows.
     */
    private List<InventoryStockReport> createStockReportOnDate(InventoryStockReportDTO dto) {
        Long inventoryId = resolveInventoryId(dto);
        Inventory inventory = inventoryRepo.findById(inventoryId)
                .orElseThrow(() -> new RuntimeException(massagesUtil.languageProcess("inventory.not.found", null)));

        LocalDateTime targetDateTime = Objects.requireNonNullElse(dto.getCreatedAt(), LocalDate.now().atStartOfDay());
        LocalDate targetDate = targetDateTime.toLocalDate();
        LocalDateTime dayStart = targetDate.atStartOfDay();
        LocalDateTime dayEnd = targetDate.atTime(23, 59, 59);

        List<Long> targetMills = resolveTargetMills(dto);
        if (targetMills.isEmpty()) {
            throw new RuntimeException(massagesUtil.languageProcess("global.mill.notFound.message", null));
        }

        List<InventoryStockReport> savedReports = new ArrayList<>();
        int millCount = targetMills.size();

        for (int millIndex = 0; millIndex < targetMills.size(); millIndex++) {
            Long millId = targetMills.get(millIndex);
            Optional<InventoryStockReport> existingForDay = inventoryStockReportRepo
                    .findByInventoryAndMillIdAndCreatedAtBetweenAndDeletedFalse(inventoryId, millId, dayStart, dayEnd);
            boolean isNew = existingForDay.isEmpty();

            InventoryStockReport entity = existingForDay
                    .orElseGet(() -> buildNewStockReport(inventory, millId, dayStart));

            applyStockValues(dto, entity, millCount, millIndex);
            entity.setAssociatedMillIds(List.of(millId));
            entity = inventoryStockReportRepo.saveAndFlush(entity);

            if (isNew) {
                inventoryStockReportRepo.updateCreatedAt(entity.getId(), dayStart);
                entity.setCreatedAt(dayStart);
            }

            recascadeOpeningFromDate(inventoryId, millId, targetDate);
            savedReports.add(entity);
        }

        return savedReports;
    }

    private InventoryStockReport buildNewStockReport(Inventory inventory, Long millId, LocalDateTime dayStart) {
        BigDecimal opening = inventoryStockReportRepo
                .findLastInventoryStockBefore(inventory.getId(), millId, dayStart)
                .map(this::computeClosingStockFromEntity)
                .orElse(BigDecimal.ZERO);

        return InventoryStockReport.builder()
                .inventory(inventory)
                .millId(millId)
                .openingStock(opening)
                .receivedStock(BigDecimal.ZERO)
                .issuedStock(BigDecimal.ZERO)
                .paltiStock(BigDecimal.ZERO)
                .productionStock(BigDecimal.ZERO)
                .unusedStock(BigDecimal.ZERO)
                .shortageStock(BigDecimal.ZERO)
                .excessStock(BigDecimal.ZERO)
                .build();
    }

    /**
     * Recomputes opening stock for all persisted rows after {@code changedDate}
     * for the same inventory and mill.
     */
    private void recascadeOpeningFromDate(Long inventoryId, Long millId, LocalDate changedDate) {
        LocalDateTime dayStart = changedDate.atStartOfDay();
        LocalDateTime dayEnd = changedDate.atTime(23, 59, 59);

        BigDecimal runningClosing = inventoryStockReportRepo
                .findByInventoryAndMillIdAndCreatedAtBetweenAndDeletedFalse(inventoryId, millId, dayStart, dayEnd)
                .map(this::computeClosingStockFromEntity)
                .orElse(BigDecimal.ZERO);

        List<InventoryStockReport> subsequentReports = inventoryStockReportRepo
                .findAllByInventoryIdAndMillIdAndDeletedFalseAndCreatedAtAfterOrderByCreatedAtAsc(
                        inventoryId, millId, dayEnd);

        if (subsequentReports.isEmpty()) {
            return;
        }

        List<InventoryStockReport> toSave = new ArrayList<>();
        for (InventoryStockReport report : subsequentReports) {
            report.setOpeningStock(runningClosing);
            runningClosing = computeClosingStockFromEntity(report);
            toSave.add(report);
        }
        inventoryStockReportRepo.saveAll(toSave);
        log.info("recascadeOpeningFromDate: updated opening for {} inventory stock rows after {} (inventoryId={}, millId={})",
                toSave.size(), changedDate, inventoryId, millId);
    }

    private Long resolveInventoryId(InventoryStockReportDTO dto) {
        if (dto.getInventoryId() != null) {
            return dto.getInventoryId();
        }
        if (dto.getInventory() != null && dto.getInventory().getId() != null) {
            return dto.getInventory().getId();
        }
        throw new RuntimeException(massagesUtil.languageProcess("inventory.not.found", null));
    }

    private List<Long> resolveTargetMills(InventoryStockReportDTO dto) {
        if (dto.getMillIds() != null && !dto.getMillIds().isEmpty()) {
            return dto.getMillIds();
        }
        if (dto.getAssociatedMillIds() != null && !dto.getAssociatedMillIds().isEmpty()) {
            return dto.getAssociatedMillIds();
        }
        return resolveMills(null);
    }

    private void applyStockValues(InventoryStockReportDTO dto, InventoryStockReport entity, int millCount, int millIndex) {
        if (millCount <= 1) {
            applyUpdates(dto, entity);
            return;
        }
        entity.setPaltiStock(splitAcrossMills(dto.getPaltiStock(), millCount, millIndex));
        entity.setProductionStock(splitAcrossMills(dto.getProductionStock(), millCount, millIndex));
        entity.setUnusedStock(splitAcrossMills(dto.getUnusedStock(), millCount, millIndex));
        entity.setShortageStock(splitAcrossMills(dto.getShortageStock(), millCount, millIndex));
        entity.setExcessStock(splitAcrossMills(dto.getExcessStock(), millCount, millIndex));
    }

    private BigDecimal splitAcrossMills(BigDecimal total, int millCount, int millIndex) {
        BigDecimal safeTotal = Objects.requireNonNullElse(total, BigDecimal.ZERO);
        if (millCount <= 1) {
            return safeTotal;
        }
        BigDecimal base = safeTotal.divide(BigDecimal.valueOf(millCount), 3, RoundingMode.DOWN);
        if (millIndex == millCount - 1) {
            return safeTotal.subtract(base.multiply(BigDecimal.valueOf(millCount - 1)));
        }
        return base;
    }

    /**
     * Applies updates from the DTO to the entity.
     *
     * @param dto    The inventory stock report DTO.
     * @param entity The inventory stock report entity.
     */
    private void applyUpdates(InventoryStockReportDTO dto, InventoryStockReport entity) {
        PartialUpdateUtil.updateIfNotNull(dto.getPaltiStock(), entity::setPaltiStock);
        PartialUpdateUtil.updateIfNotNull(dto.getProductionStock(), entity::setProductionStock);
        PartialUpdateUtil.updateIfNotNull(dto.getUnusedStock(), entity::setUnusedStock);
        PartialUpdateUtil.updateIfNotNull(dto.getShortageStock(), entity::setShortageStock);
        PartialUpdateUtil.updateIfNotNull(dto.getExcessStock(), entity::setExcessStock);
    }


    /**
     * Retrieves inventory information for a specific category.
     * Supports multi-language retrieval of product names and specifications.
     *
     * @param millId optional mill ID filter; if null, sums stock across all user mills
     * @return List of inventory products belonging to the specified category.
     */
    public List<InventoryProduct> getProductInfo(Long millId) {
        List<Long> millIds = resolveMills(millId);
        List<Inventory> inventories = inventoryRepo.findAllByDeletedFalse();

        Map<String, List<Inventory>> groupedData = inventories.stream()
                .collect(Collectors.groupingBy(Inventory::getName));

        return groupedData.values().stream().map(inventoryList -> {
            Inventory sampleProduct = inventoryList.get(0);
            String productName = LanguageDetect.getFieldValue(sampleProduct, "name");

            List<InventoryProductSpec> productSpecs = inventoryList.stream()
                    .map(inventory -> {
                        // Aggregate stock from all mills
                        BigDecimal closingStock = BigDecimal.ZERO;
                        for (Long mId : millIds) {
                            InventoryStockReport lastInventoryStock = inventoryStockReportRepo.findLastInventoryStock(inventory.getId(), mId)
                                    .orElse(InventoryStockReport.builder().build());
                            closingStock = closingStock.add(computeClosingStockFromEntity(lastInventoryStock));
                        }

                        return new InventoryProductSpec(
                                LanguageDetect.getFieldValue(inventory, "productSpecs"),
                                inventory.getStockKeepingUnit(),
                                inventory.getQuantityType(),
                                Objects.requireNonNullElse(LanguageDetect.getListFieldValue(inventory, "make"), List.of()),
                                closingStock
                        );
                    })
                    .collect(Collectors.toList());

            return new InventoryProduct(productName, productSpecs);
        }).collect(Collectors.toList());
    }

    /**
     * Retrieves all inventory items with their current closing stock.
     *
     * @param count   max records to return (0 = no limit)
     * @param search  optional search term
     * @param millId  optional mill filter; if null, stock is summed across the caller's
     *                connected mills (ADMIN sees all mills)
     * @return List of inventory DTOs with {@code stockQuantity} set to the closing stock.
     */
    public List<InventoryDTO> getAllInventory(int count, String search, Long millId) {
        List<Long> mills = resolveMills(millId);
        List<Inventory> inventories;

        if (StringUtils.hasLength(search)) {
            if (count > 0) {
                inventories = inventoryRepo.collectAllBySearching(search, Pageable.ofSize(count)).getContent();
            } else {
                inventories = inventoryRepo.collectAllBySearching(search);
            }
        } else {
            if (count > 0) {
                inventories = inventoryRepo.findAllByDeletedFalse(Pageable.ofSize(count)).getContent();
            } else {
                inventories = inventoryRepo.findAllByDeletedFalse();
            }
        }

        return inventories.stream()
                .map(inventory -> {
                    InventoryDTO inventoryDTO = mapFromInventoryEntity(inventory);
                    inventoryDTO.setCategory(LanguageDetect.getFieldValue(inventory, "category"));
                    inventoryDTO.setName(LanguageDetect.getFieldValue(inventory, "name"));
                    inventoryDTO.setProductSpecs(LanguageDetect.getFieldValue(inventory, "productSpecs"));
                    inventoryDTO.setMake(Objects.requireNonNullElse(LanguageDetect.getListFieldValue(inventory, "make"), List.of()));

                    // Compute closing stock across resolved mills
                    BigDecimal closingStock = BigDecimal.ZERO;
                    for (Long mId : mills) {
                        InventoryStockReport lastReport = inventoryStockReportRepo
                                .findLastInventoryStock(inventory.getId(), mId)
                                .orElse(InventoryStockReport.builder().build());
                        closingStock = closingStock.add(computeClosingStockFromEntity(lastReport));
                    }
                    inventoryDTO.setStockQuantity(closingStock);
                    return inventoryDTO;
                })
                .collect(Collectors.toList());
    }

    /**
     * Creates a new inventory record.
     *
     * @param inventoryDTO The inventory data transfer object.
     * @return The created inventory DTO.
     */
    @Transactional
    public InventoryDTO createInventory(InventoryDTO inventoryDTO) {
        Inventory inventory = modelMapper.map(inventoryDTO, Inventory.class);
        inventory.setCategory(StringUtils.capitalize(inventory.getCategory()).trim());
        if (!StringUtils.hasText(inventory.getHsnCode())) {
            inventory.setHsnCode("1000001");
        }
        Inventory newInventory = inventoryRepo.saveAndFlush(inventory);

        // Create stock report for each mill
        List<Long> userMills = userAuthProvider.getUserDetails().getMills();
        if (userMills != null && !userMills.isEmpty()) {
            for (Long millId : userMills) {
                InventoryStockReport inventoryStockReport = InventoryStockReport.builder()
                        .inventory(newInventory)
                        .millId(millId)
                        .openingStock(Objects.requireNonNullElse(inventoryDTO.getStockQuantity(), BigDecimal.ZERO))
                        .build();
                inventoryStockReportRepo.save(inventoryStockReport);
            }
        }
        inventoryStockReportRepo.flush();
        newInventory.setStockKeepingUnit(createSKUKey(newInventory));
        newInventory.setQuantityType(Objects.requireNonNullElse(newInventory.getQuantityType(), InventoryEnums.QuantityType.NONE));

        return mapFromInventoryEntity(inventoryRepo.save(newInventory));
    }

    /**
     * Creates multiple inventory records in batch.
     * If a product with the same name + category + productSpecs already exists,
     * the stockQuantity is added to the opening stock of the specified mill(s)
     * instead of creating a duplicate inventory entry.
     * When {@code millId} is absent in a DTO, the quantity is applied to ALL user mills.
     *
     * @param inventoryDTOList List of inventory DTOs (each may carry a {@code millId} field).
     * @return List of created or updated inventory DTOs.
     */
    @Transactional
    public List<InventoryDTO> createBatchInventory(List<InventoryDTO> inventoryDTOList) {
        List<InventoryDTO> inventoryDtos = new ArrayList<>();
        inventoryDTOList.forEach(inventoryDTO -> {
            if (inventoryDTO == null) {
                return;
            }
            try {
                String nameKey     = Objects.requireNonNullElse(inventoryDTO.getName(), "").trim();
                if (!StringUtils.hasText(nameKey)) {
                    return;
                }
                String categoryKey = Objects.requireNonNullElse(inventoryDTO.getCategory(), "").trim();
                String specsKey    = Objects.requireNonNullElse(inventoryDTO.getProductSpecs(), "").trim();

                // Determine target mills: explicit millId → single mill; absent → all user mills
                Long explicitMillId = inventoryDTO.getMillId();
                List<Long> targetMills;
                if (explicitMillId != null) {
                    targetMills = List.of(explicitMillId);
                } else {
                    targetMills = Objects.requireNonNullElse(
                            userAuthProvider.getUserDetails().getMills(), List.<Long>of());
                }

                BigDecimal stockQty = Objects.requireNonNullElse(inventoryDTO.getStockQuantity(), BigDecimal.ZERO);

                // Check if product already exists by natural key (name + category + productSpecs)
                Optional<Inventory> existingInventoryOpt = inventoryRepo.findByNaturalKey(nameKey, categoryKey, specsKey);

                if (existingInventoryOpt.isPresent()) {
                    // Product exists — update opening stock for each target mill
                    Inventory existingInventory = existingInventoryOpt.get();

                    for (Long millId : targetMills) {
                        Optional<InventoryStockReport> latestStockOpt =
                                inventoryStockReportRepo.findLastInventoryStock(existingInventory.getId(), millId);

                        if (latestStockOpt.isPresent()) {
                            InventoryStockReport stockReport = latestStockOpt.get();
                            stockReport.setOpeningStock(
                                    Objects.requireNonNullElse(stockReport.getOpeningStock(), BigDecimal.ZERO).add(stockQty)
                            );
                            inventoryStockReportRepo.save(stockReport);
                        } else {
                            // No stock report for this mill yet — create one
                            InventoryStockReport newStockReport = InventoryStockReport.builder()
                                    .inventory(existingInventory)
                                    .millId(millId)
                                    .openingStock(stockQty)
                                    .build();
                            inventoryStockReportRepo.save(newStockReport);
                        }
                    }
                    inventoryStockReportRepo.flush();
                    inventoryDtos.add(mapFromInventoryEntity(existingInventory));
                    log.info("Inventory '{}' already exists (id={}); updated stock for mills {}",
                            nameKey, existingInventory.getId(), targetMills);
                } else {
                    // New product — create inventory entity
                    Inventory inventory = modelMapper.map(inventoryDTO, Inventory.class);
                    if (!StringUtils.hasText(inventory.getHsnCode())) {
                        inventory.setHsnCode("1000001");
                    }
                    Inventory newInventory = inventoryRepo.save(inventory);

                    // Collect all mills that need a stock report entry
                    List<Long> millsToInit = new ArrayList<>(targetMills);
                    // Ensure remaining user mills also get a zero-stock entry
                    List<Long> userMills = Objects.requireNonNullElse(
                            userAuthProvider.getUserDetails().getMills(), List.<Long>of());
                    for (Long millId : userMills) {
                        if (!millsToInit.contains(millId)) {
                            millsToInit.add(millId);
                        }
                    }

                    for (Long millId : millsToInit) {
                        // targetMills all receive the full quantity; extra mills get zero
                        BigDecimal qty = targetMills.contains(millId) ? stockQty : BigDecimal.ZERO;
                        InventoryStockReport inventoryStockReport = InventoryStockReport.builder()
                                .inventory(newInventory)
                                .millId(millId)
                                .openingStock(qty)
                                .build();
                        inventoryStockReportRepo.save(inventoryStockReport);
                    }
                    inventoryStockReportRepo.flush();

                    newInventory.setStockKeepingUnit(createSKUKey(newInventory));
                    newInventory.setQuantityType(Objects.requireNonNullElse(
                            newInventory.getQuantityType(), InventoryEnums.QuantityType.NONE));
                    inventoryDtos.add(mapFromInventoryEntity(inventoryRepo.save(newInventory)));
                }
            } catch (Exception e) {
                log.error("Error creating/updating inventory {} : {}", inventoryDTO.getName(), e.getMessage());
                throw new RuntimeException(massagesUtil.languageProcess("inventory.creation.error", null));
            }
        });
        return inventoryDtos;
    }

    /**
     * Updates an existing inventory record.
     *
     * @param inventoryDTO The inventory data transfer object with updated values.
     * @return The updated inventory DTO.
     */
    public InventoryDTO updateInventory(InventoryDTO inventoryDTO) {
        Inventory inventory = inventoryRepo.findById(inventoryDTO.getId()).orElseThrow(
                () -> new RuntimeException(massagesUtil.languageProcess("inventory.not.found", null))
        );

        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getCategory(), inventory::setCategory);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getCategoryHindi(), inventory::setCategoryHindi);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getName(), inventory::setName);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getNameHindi(), inventory::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getProductSpecs(), inventory::setProductSpecs);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getProductSpecsHindi(), inventory::setProductSpecsHindi);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getMake(), inventory::setMake);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getMakeHindi(), inventory::setMakeHindi);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getQuantityType(), inventory::setQuantityType);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getHsnCode(), inventory::setHsnCode);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getTallyItemName(), inventory::setTallyItemName);
        PartialUpdateUtil.updateIfNotNull(inventoryDTO.getTallyPurchaseAccountName(), inventory::setTallyPurchaseAccountName);

        return mapFromInventoryEntity(inventoryRepo.save(inventory));
    }

    /**
     * Soft deletes an inventory record by marking it as deleted.
     *
     * @param id The inventory ID.
     * @return The deleted inventory DTO.
     */
    public InventoryDTO deleteInventory(Long id) {
        Inventory inventory = inventoryRepo.findByIdAndDeletedFalse(id).orElseThrow(
                () -> new RuntimeException(massagesUtil.languageProcess("inventory.not.found", null))
        );
        inventory.setDeleted(true);
        return mapFromInventoryEntity(inventoryRepo.save(inventory));
    }

    /**
     * Resolves the list of mill IDs to use for stock queries.
     * <ul>
     *   <li>Explicit {@code millId} → singleton list of that mill.</li>
     *   <li>ADMIN (no explicit mill) → ALL active mills in the system.</li>
     *   <li>Other roles (no explicit mill) → only the mills the current user is connected to.</li>
     * </ul>
     */
    private List<Long> resolveMills(Long millId) {
        if (millId != null) {
            return List.of(millId);
        }
        boolean isAdmin = userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name());
        if (isAdmin) {
            return millRepo.findAllMillIds();
        }
        return Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
    }

    /**
     * Generates a unique Stock Keeping Unit (SKU) key.
     *
     * @param inventory The inventory entity.
     * @return The generated SKU key.
     */
    private String createSKUKey(Inventory inventory) {
        return inventory.getName() + inventory.getProductSpecs() + inventory.getId();
    }

    public List<InventoryDTO> stockUpdateReport(int count, String search) {

        // For ADMIN show all mills; for other roles, show only user-connected mills
        List<Long> millIds = resolveMills(null);

        Pageable pageable = count > 0 ? Pageable.ofSize(count) : Pageable.unpaged();
        List<Inventory> inventories;

        if (StringUtils.hasLength(search)) {
            inventories = inventoryRepo.collectAllBySearching(search, pageable).getContent();
        } else {
            inventories = inventoryRepo.findAllByDeletedFalse(pageable).getContent();
        }

        return inventories.stream()
                .map(inventory -> {
                    InventoryDTO mapped = mapFromInventoryEntity(inventory);
                    mapped.setCategory(LanguageDetect.getFieldValue(inventory, "category"));
                    mapped.setName(LanguageDetect.getFieldValue(inventory, "name"));
                    mapped.setProductSpecs(LanguageDetect.getFieldValue(inventory, "productSpecs"));
                    mapped.setMake(Objects.requireNonNullElse(LanguageDetect.getListFieldValue(inventory, "make"), List.of()));

                    List<InventoryRequestDTO> storeRequests = inventory.getInventoryRequests().stream()
                            .filter(request -> request.getType().equals(InventoryEnums.StockType.BUY) &&
                                    List.of(InventoryEnums.ApprovalStatus.DH_APPROVED,
                                            InventoryEnums.ApprovalStatus.APPROVED,
                                            InventoryEnums.ApprovalStatus.DELIVERED,
                                            InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED,
                                            InventoryEnums.ApprovalStatus.FULL_DELIVERED,
                                            InventoryEnums.ApprovalStatus.CANCEL_DELIVERED
                                    ).contains(request.getRequestStatus()) &&
                                    containsRequisitionMills(request.getMillIds(), millIds)
                            ).map(request -> {
                                InventoryRequestDTO dto = super.mapFromInventoryRequest(request);
                                if (InventoryEnums.ApprovalStatus.CANCEL_DELIVERED.equals(request.getRequestStatus())) {
                                    dto.setRejected(true);
                                }
                                return dto;
                            })
                            .toList();

                    List<InventoryRequestDTO> consumeRequests = inventory.getInventoryRequests().stream()
                            .filter(request -> request.getType() == InventoryEnums.StockType.USED
                                    && containsRequisitionMills(request.getMillIds(), millIds))
                            .map(super::mapFromInventoryRequest)
                            .toList();
                    mapped.setStoreRequests(storeRequests);
                    mapped.setConsumeRequests(consumeRequests);
                    return mapped;
                })
                .collect(Collectors.toList());
    }

    /**
     * Checks whether the mill(s) explicitly associated with a requisition overlap with the
     * caller's allowed mill list.
     * <p>
     * Uses {@code request.getMillIds()} — the mill(s) selected at requisition-creation time —
     * rather than the BaseEntity {@code associatedMillIds}, so stock updates and deliveries
     * are always scoped to the mill that was chosen when the requisition was raised.
     *
     * @param requestMillIds the mill IDs stored on the requisition (may be null / empty)
     * @param userMillIds    the mills the current user (or ADMIN) can see
     */
    private boolean containsRequisitionMills(List<Long> requestMillIds, List<Long> userMillIds) {
        if (requestMillIds == null || requestMillIds.isEmpty()) {
            // Fall back to associatedMillIds check via the same user-mill list
            return false;
        }
        for (Long millId : userMillIds) {
            if (requestMillIds.contains(millId)) {
                return true;
            }
        }
        return false;
    }
}
