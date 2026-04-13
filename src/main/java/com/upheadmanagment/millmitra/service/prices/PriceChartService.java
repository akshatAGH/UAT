/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.prices.PriceChartCreateRequest;
import com.upheadmanagment.millmitra.dto.request_response.prices.PriceChartResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.PriceChartUpdateRequest;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.prices.PriceChart;
import com.upheadmanagment.millmitra.entity.prices.PriceChartItem;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.prices.PriceChartItemRepo;
import com.upheadmanagment.millmitra.repository.prices.PriceChartRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PriceChartService extends BaseService {

    @Autowired
    private PriceChartRepo priceChartRepo;
    @Autowired
    private PriceChartItemRepo priceChartItemRepo;
    @Autowired
    private ExMillPriceRepo exMillPriceRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get all price charts with optional millId filter.
     */
    @org.springframework.transaction.annotation.Transactional
    public List<PriceChartResponse> getAll(Long millId) {
        if (millId != null) {
            return priceChartRepo.findAllByMillIdAndDeletedFalseOrderByChartDateDesc(millId)
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
        }
        return priceChartRepo.findAllByDeletedFalseOrderByChartDateDesc()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get price chart by ID.
     */
    @org.springframework.transaction.annotation.Transactional
    public PriceChartResponse getById(Long id) throws EntityNotFoundException {
        PriceChart entity = priceChartRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));
        return mapToResponse(entity);
    }

    /**
     * Get price charts by date with optional millId filter.
     */
    @org.springframework.transaction.annotation.Transactional
    public List<PriceChartResponse> getByDate(LocalDate date, Long millId) {
        if (millId != null) {
            return priceChartRepo.findAllByChartDateAndMillIdAndDeletedFalse(date, millId)
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
        }
        return priceChartRepo.findAllByChartDateAndDeletedFalse(date)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get price charts between date range with optional millId filter.
     */
    @org.springframework.transaction.annotation.Transactional
    public List<PriceChartResponse> getByDateRange(LocalDate startDate, LocalDate endDate, Long millId) {
        if (millId != null) {
            return priceChartRepo.findAllByChartDateBetweenAndMillIdAndDeletedFalse(startDate, endDate, millId)
                    .stream()
                    .map(this::mapToResponse)
                    .collect(Collectors.toList());
        }
        return priceChartRepo.findAllByChartDateBetweenAndDeletedFalse(startDate, endDate)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Create a new price chart from ExMill price IDs.
     * Separates products into general (internalBrand=true) and branded (internalBrand=false).
     */
    @Transactional
    public PriceChartResponse create(PriceChartCreateRequest request) throws InvalidArgumentException, EntityNotFoundException {
        if (request.getChartDate() == null) {
            request.setChartDate(LocalDate.now());
        }

        if (request.getExMillPriceIds() == null || request.getExMillPriceIds().isEmpty()) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("priceChart.exMillPriceIds.required", null));
        }

        // Create the price chart entity
        PriceChart priceChart = PriceChart.builder()
                .chartDate(request.getChartDate())
                .chartName(request.getChartName())
                .generalProducts(new ArrayList<>())
                .brandedProducts(new ArrayList<>())
                .build();

        priceChart = priceChartRepo.save(priceChart);

        // Process each ExMill price ID
        for (Long exMillPriceId : request.getExMillPriceIds()) {
            ExMillPrice exMillPrice = exMillPriceRepo.findByIdAndDeletedFalse(exMillPriceId).orElse(null);
            if (exMillPrice == null) continue;

            ProductBagMapping productBagMapping = productBagMappingRepo
                    .findByIdAndDeletedFalse(exMillPrice.getProductBagMappingId())
                    .orElse(null);
            if (productBagMapping == null) continue;

            PriceChartItem item = createPriceChartItem(exMillPrice, productBagMapping, priceChart);
            priceChartItemRepo.save(item);

            // Add to appropriate list based on internalBrand
            if (productBagMapping.isInternalBrand()) {
                priceChart.getGeneralProducts().add(item);
            } else {
                priceChart.getBrandedProducts().add(item);
            }
        }

        priceChart = priceChartRepo.save(priceChart);
        return mapToResponse(priceChart);
    }

    /**
     * Update price chart (chart details, MRP modifications, add/remove items).
     */
    @Transactional
    public PriceChartResponse update(PriceChartUpdateRequest request) throws EntityNotFoundException {
        PriceChart priceChart = priceChartRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        // Update chart fields if provided
        PartialUpdateUtil.updateIfNotNull(request.getChartName(), priceChart::setChartName);
        PartialUpdateUtil.updateIfNotNull(request.getChartDate(), priceChart::setChartDate);

        // Update individual items (MRP, prices etc.)
        if (request.getItemUpdates() != null) {
            for (PriceChartUpdateRequest.ItemUpdate itemUpdate : request.getItemUpdates()) {
                priceChartItemRepo.findByIdAndDeletedFalse(itemUpdate.getItemId())
                        .ifPresent(item -> {
                            PartialUpdateUtil.updateIfNotNull(itemUpdate.getMrpPerUnit(), item::setMrpPerUnit);
                            PartialUpdateUtil.updateIfNotNull(itemUpdate.getPricePerUnit(), item::setPricePerUnit);
                            PartialUpdateUtil.updateIfNotNull(itemUpdate.getPricePerQuintal(), item::setPricePerQuintal);
                            PartialUpdateUtil.updateIfNotNull(itemUpdate.getGstAmount(), item::setGstAmount);
                            PartialUpdateUtil.updateIfNotNull(itemUpdate.getNetPricePerUnit(), item::setNetPricePerUnit);
                            PartialUpdateUtil.updateIfNotNull(itemUpdate.getGstPercentage(), item::setGstPercentage);

                            priceChartItemRepo.save(item);
                        });
            }
        }

        // Remove items if specified
        if (request.getRemoveItemIds() != null && !request.getRemoveItemIds().isEmpty()) {
            for (Long itemId : request.getRemoveItemIds()) {
                priceChartItemRepo.findByIdAndDeletedFalse(itemId)
                        .ifPresent(item -> {
                            item.setDeleted(true);
                            priceChartItemRepo.save(item);
                        });
            }
        }

        // Add new items by ExMillPrice IDs
        if (request.getAddExMillPriceIds() != null && !request.getAddExMillPriceIds().isEmpty()) {
            for (Long exMillPriceId : request.getAddExMillPriceIds()) {
                addItemToChart(priceChart, exMillPriceId, null);
            }
        }

        // Add new items with custom values
        if (request.getAddItems() != null && !request.getAddItems().isEmpty()) {
            for (PriceChartUpdateRequest.NewItemRequest newItem : request.getAddItems()) {
                addItemToChart(priceChart, newItem.getExMillPriceId(), newItem.getMrpPerUnit());
            }
        }

        priceChart = priceChartRepo.save(priceChart);
        return mapToResponse(priceChart);
    }

    /**
     * Helper method to add an item to a chart with optional custom values.
     */
    private void addItemToChart(PriceChart priceChart, Long exMillPriceId,
                                BigDecimal customMrp) {
        if (exMillPriceId == null) return;

        ExMillPrice exMillPrice = exMillPriceRepo.findByIdAndDeletedFalse(exMillPriceId).orElse(null);
        if (exMillPrice == null) return;

        ProductBagMapping productBagMapping = productBagMappingRepo
                .findByIdAndDeletedFalse(exMillPrice.getProductBagMappingId())
                .orElse(null);
        if (productBagMapping == null) return;

        PriceChartItem item = createPriceChartItem(exMillPrice, productBagMapping, priceChart);

        // Apply custom values if provided
        if (customMrp != null) {
            item.setMrpPerUnit(customMrp);
        }

        priceChartItemRepo.save(item);

        if (productBagMapping.isInternalBrand()) {
            priceChart.getGeneralProducts().add(item);
        } else {
            priceChart.getBrandedProducts().add(item);
        }
    }

    /**
     * Add more ExMill prices to an existing price chart.
     */
    @Transactional
    public PriceChartResponse addItemsToChart(Long chartId, List<Long> exMillPriceIds) throws EntityNotFoundException {
        PriceChart priceChart = priceChartRepo.findByIdAndDeletedFalse(chartId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        for (Long exMillPriceId : exMillPriceIds) {
            ExMillPrice exMillPrice = exMillPriceRepo.findByIdAndDeletedFalse(exMillPriceId).orElse(null);
            if (exMillPrice == null) continue;

            ProductBagMapping productBagMapping = productBagMappingRepo
                    .findByIdAndDeletedFalse(exMillPrice.getProductBagMappingId())
                    .orElse(null);
            if (productBagMapping == null) continue;

            PriceChartItem item = createPriceChartItem(exMillPrice, productBagMapping, priceChart);
            priceChartItemRepo.save(item);

            if (productBagMapping.isInternalBrand()) {
                priceChart.getGeneralProducts().add(item);
            } else {
                priceChart.getBrandedProducts().add(item);
            }
        }

        priceChart = priceChartRepo.save(priceChart);
        return mapToResponse(priceChart);
    }

    /**
     * Remove an item from price chart.
     */
    @Transactional
    public PriceChartResponse removeItemFromChart(Long chartId, Long itemId) throws EntityNotFoundException {
        PriceChart priceChart = priceChartRepo.findByIdAndDeletedFalse(chartId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        PriceChartItem item = priceChartItemRepo.findByIdAndDeletedFalse(itemId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        item.setDeleted(true);
        priceChartItemRepo.save(item);

        // Refresh and return
        priceChart = priceChartRepo.findByIdAndDeletedFalse(chartId).orElse(priceChart);
        return mapToResponse(priceChart);
    }

    /**
     * Delete a price chart (soft delete).
     */
    @Transactional
    public PriceChartResponse delete(Long id) throws EntityNotFoundException {
        PriceChart priceChart = priceChartRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        // Soft delete all items
        priceChart.getGeneralProducts().forEach(item -> {
            item.setDeleted(true);
            priceChartItemRepo.save(item);
        });
        priceChart.getBrandedProducts().forEach(item -> {
            item.setDeleted(true);
            priceChartItemRepo.save(item);
        });

        // Soft delete the chart
        priceChart.setDeleted(true);
        priceChart = priceChartRepo.save(priceChart);
        return mapToResponse(priceChart);
    }

    /**
     * Create a PriceChartItem from ExMillPrice and ProductBagMapping.
     */
    private PriceChartItem createPriceChartItem(ExMillPrice exMillPrice, ProductBagMapping productBagMapping, PriceChart priceChart) {
        boolean isInternalBrand = productBagMapping.isInternalBrand();

        // Build product name
        String productName = buildProductName(productBagMapping);

        // Build package size string
        String packageSize = buildPackageSize(exMillPrice, productBagMapping);

        // Get price per quintal
        BigDecimal pricePerQuintal = Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO);

        // Calculate price per unit
        BigDecimal pricePerUnit = calculatePricePerUnit(exMillPrice, productBagMapping);

        // GST calculations (only for branded products)
        BigDecimal gstPercentage = BigDecimal.ZERO;
        BigDecimal gstAmount = BigDecimal.ZERO;
        BigDecimal netPricePerUnit = pricePerUnit;

        if (!isInternalBrand) {
            gstPercentage = Objects.requireNonNullElse(
                    productBagMapping.getGstPercentage(),
                    Objects.requireNonNullElse(exMillPrice.getGst(), BigDecimal.ZERO)
            );

            if (gstPercentage.compareTo(BigDecimal.ZERO) > 0) {
                gstAmount = pricePerUnit.multiply(gstPercentage)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                netPricePerUnit = pricePerUnit.add(gstAmount);
            }
        }

        // MRP is initially same as net price per unit
        BigDecimal mrpPerUnit = netPricePerUnit;

        PriceChartItem item = PriceChartItem.builder()
                .exMillPriceId(exMillPrice.getId())
                .productBagMappingId(productBagMapping.getId())
                .productName(productName)
                .packageSize(packageSize)
                .pricePerQuintal(pricePerQuintal)
                .pricePerUnit(pricePerUnit)
                .gstPercentage(gstPercentage)
                .gstAmount(gstAmount)
                .netPricePerUnit(netPricePerUnit)
                .mrpPerUnit(mrpPerUnit)
                .internalBrand(isInternalBrand)
                .build();

        // Set the appropriate parent relationship
        if (isInternalBrand) {
            item.setPriceChart(priceChart);
        } else {
            item.setPriceChartBranded(priceChart);
        }

        return item;
    }

    /**
     * Build product name from ProductBagMapping.
     */
    private String buildProductName(ProductBagMapping productBagMapping) {
        if (productBagMapping.getProduct() != null) {
            return productBagMapping.getProduct().getProductName();
        }
        return "Unknown Product";
    }

    /**
     * Build package size string based on product type.
     */
    private String buildPackageSize(ExMillPrice exMillPrice, ProductBagMapping productBagMapping) {
        if (productBagMapping.isInternalBrand()) {
            // For general products: just the bag weight (e.g., "50")
            return productBagMapping.getBagWeight() != null ? String.valueOf(productBagMapping.getBagWeight().intValue()) : "0";
        } else {
            // For branded products: format like "20*500GM"
            if (exMillPrice.getNoPerUnit() != null && exMillPrice.getWeightPerUnit() != null) {
                int noPerUnit = exMillPrice.getNoPerUnit().intValue();
                int weightPerUnit = exMillPrice.getWeightPerUnit().intValue();
                String weightUnit = weightPerUnit >= 1000 ? "KG" : "GM";
                int displayWeight = weightPerUnit >= 1000 ? weightPerUnit / 1000 : weightPerUnit;
                return noPerUnit + "*" + displayWeight + weightUnit;
            }
            return productBagMapping.getBagWeight() != null ? String.valueOf(productBagMapping.getBagWeight().intValue()) : "0";
        }
    }

    /**
     * Calculate price per unit from ExMillPrice.
     */
    private BigDecimal calculatePricePerUnit(ExMillPrice exMillPrice, ProductBagMapping productBagMapping) {
        if (exMillPrice.getUnitPricePerBag() != null && exMillPrice.getUnitPricePerBag().compareTo(BigDecimal.ZERO) > 0) {
            return exMillPrice.getUnitPricePerBag();
        }

        if (exMillPrice.getUnitPricePerQuintal() != null) {
            double bagWeight = productBagMapping.getBagWeight() != null ? productBagMapping.getBagWeight() : 0.0;
            if (bagWeight > 0) {
                return exMillPrice.getUnitPricePerQuintal()
                        .multiply(BigDecimal.valueOf(bagWeight))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            }
        }

        return BigDecimal.ZERO;
    }

    /**
     * Map PriceChart entity to response DTO in the expected format.
     */
    private PriceChartResponse mapToResponse(PriceChart entity) {
        List<PriceChartResponse.GeneralProductItem> generalProducts = entity.getGeneralProducts().stream()
                .filter(item -> !item.isDeleted())
                .map(item -> PriceChartResponse.GeneralProductItem.builder()
                        .id(item.getId())
                        .exMillId(item.getExMillPriceId())
                        .product(item.getProductName())
                        .packageSize(item.getPackageSize())
                        .pricePerQuintal(item.getPricePerQuintal())
                        .pricePerUnit(item.getPricePerUnit())
                        .build())
                .collect(Collectors.toList());

        List<PriceChartResponse.BrandedProductItem> brandedProducts = entity.getBrandedProducts().stream()
                .filter(item -> !item.isDeleted())
                .map(item -> PriceChartResponse.BrandedProductItem.builder()
                        .id(item.getId())
                        .product(item.getProductName())
                        .packageSize(item.getPackageSize())
                        .pricePerUnit(item.getPricePerUnit())
                        .pricePerQuintal(item.getPricePerQuintal())
                        .gst(item.getGstAmount())
                        .netPricePerUnit(item.getNetPricePerUnit())
                        .mrpPerUnit(item.getMrpPerUnit())
                        .build())
                .collect(Collectors.toList());

        // Build expense chart sections
        List<PriceChartResponse.ExpenseChartSection> expenseChart = new ArrayList<>();

        if (!generalProducts.isEmpty()) {
            expenseChart.add(PriceChartResponse.ExpenseChartSection.builder()
                    .generalProducts(generalProducts)
                    .build());
        }

        if (!brandedProducts.isEmpty()) {
            expenseChart.add(PriceChartResponse.ExpenseChartSection.builder()
                    .brandedProduct(brandedProducts)
                    .build());
        }

        return PriceChartResponse.builder()
                .id(entity.getId())
                .chartDate(entity.getChartDate())
                .chartName(entity.getChartName())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .expenseChart(expenseChart)
                .build();
    }
}

