/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.request_response.inventory.StockStatementDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.RepackagingSourceStockStatementDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.inventory.StockStatement;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.StockStatementRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * StockManagementService - Comprehensive stock management service for final products
 * <p>
 * Features:
 * - Automatic opening stock carry-forward from previous day's closing
 * - Repackaging in tracking (goods received from repackaging)
 * - Production, dispatch tracking
 * - Manual adjustments support
 * - Automatic closing stock calculation
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@Slf4j
@Service
public class StockManagementService extends BaseService {
    
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private StockStatementRepo stockStatementRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private OutsourceProductStockService outsourceProductStockService;

    /**
     * Get or create stock statement for a product on a specific date
     * Automatically carries forward previous day's closing as opening stock
     */
    @Transactional
    public StockStatement getOrCreateStockStatement(Long productBagMappingId, LocalDateTime dateTime) {
        LocalDate stockDate = dateTime.toLocalDate();
        LocalDateTime startOfDay = stockDate.atStartOfDay();
        LocalDateTime endOfDay = stockDate.atTime(LocalTime.MAX);

        Optional<StockStatement> existing = stockStatementRepo
                .findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
                        productBagMappingId, startOfDay, endOfDay);

        if (existing.isPresent()) {
            return existing.get();
        }

        // Create new stock statement with opening from previous day's closing
        BigDecimal openingStock = getPreviousDayClosingStock(productBagMappingId, stockDate);

        StockStatement newStock = StockStatement.builder()
                .productBagMappingId(productBagMappingId)
                .opening(openingStock)
                .production(BigDecimal.ZERO)
                .repackagingIn(BigDecimal.ZERO)
                .dispatch(BigDecimal.ZERO)
                .adjustment(BigDecimal.ZERO)
                .closing(openingStock)
                .build();

        return stockStatementRepo.save(newStock);
    }

    /**
     * Get previous day's closing stock
     * If not found, returns ZERO
     */
    public BigDecimal getPreviousDayClosingStock(Long productBagMappingId, LocalDate currentDate) {
        LocalDate previousDate = currentDate.minusDays(1);
        LocalDateTime previousDayEnd = previousDate.atTime(LocalTime.MAX);

        Optional<StockStatement> previousStock = stockStatementRepo
                .findTop1ByProductBagMappingIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(
                        productBagMappingId, previousDayEnd);

        if (previousStock.isPresent()) {
            BigDecimal closing = previousStock.get().getClosing();
            if (closing != null) {
                return closing;
            }
            // Calculate closing if not set
            return calculateClosingStock(previousStock.get());
        }

        return BigDecimal.ZERO;
    }

    /**
     * Calculate closing stock from stock statement
     * Formula: opening + production + repackagingIn - dispatch + adjustment
     */
    public BigDecimal calculateClosingStock(StockStatement stock) {
        BigDecimal opening = Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO);
        BigDecimal production = Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO);
        BigDecimal repackIn = Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO);
        BigDecimal dispatch = Objects.requireNonNullElse(stock.getDispatch(), BigDecimal.ZERO);
        BigDecimal adjustment = Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO);

        return opening
                .add(production)
                .add(repackIn)
                .subtract(dispatch)
                .add(adjustment);
    }

    /**
     * Update production quantity
     */
    @Transactional
    public StockStatement updateProduction(Long productBagMappingId, BigDecimal quantity, LocalDateTime dateTime) {
        StockStatement stock = getOrCreateStockStatement(productBagMappingId, dateTime);
        BigDecimal currentProduction = Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO);
        stock.setProduction(currentProduction.add(quantity));
        stock.setClosing(calculateClosingStock(stock));
        return stockStatementRepo.save(stock);
    }

    /**
     * Update repackaging in (goods received from repackaging)
     */
    @Transactional
    public StockStatement updateRepackagingIn(Long productBagMappingId, BigDecimal quantity, LocalDateTime dateTime) {
        StockStatement stock = getOrCreateStockStatement(productBagMappingId, dateTime);
        BigDecimal currentRepackIn = Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO);
        stock.setRepackagingIn(currentRepackIn.add(quantity));
        stock.setClosing(calculateClosingStock(stock));
        StockStatement savedStock = stockStatementRepo.save(stock);

        // Deduct from parent product if applicable
        productBagMappingRepo.findByIdAndDeletedFalse(productBagMappingId).ifPresent(pbm -> {
            if (pbm.getParentProductBagMapping() != null) {
                BigDecimal parentQty = calculateParentQuantity(quantity, pbm.getOperation(), pbm.getOperationValue());
                if (parentQty.compareTo(BigDecimal.ZERO) > 0) {
                    // Deduct from parent by adding a negative adjustment
                    updateAdjustment(pbm.getParentProductBagMapping().getId(), parentQty.negate(), dateTime);
                }
            }
        });

        return savedStock;
    }

    private BigDecimal calculateParentQuantity(BigDecimal childQuantity, com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation operation, BigDecimal operationValue) {
        if (operation == null || operationValue == null || operationValue.compareTo(BigDecimal.ZERO) == 0) {
            return childQuantity;
        }
        return switch (operation) {
            case MULTIPLICATION -> childQuantity.divide(operationValue, 2, java.math.RoundingMode.HALF_UP);
            case DIVISION -> childQuantity.multiply(operationValue);
            case ADDITION -> childQuantity.subtract(operationValue);
            case SUBTRACTION -> childQuantity.add(operationValue);
            default -> childQuantity;
        };
    }

    /**
     * Update dispatch/sales quantity in bags.
     */
    @Transactional
    public StockStatement updateDispatch(Long productBagMappingId, BigDecimal quantity, LocalDateTime dateTime) {
        StockStatement stock = getOrCreateStockStatement(productBagMappingId, dateTime);
        BigDecimal currentDispatch = Objects.requireNonNullElse(stock.getDispatch(), BigDecimal.ZERO);
        stock.setDispatch(currentDispatch.add(quantity));
        stock.setClosing(calculateClosingStock(stock));
        return stockStatementRepo.save(stock);
    }

    /**
     * Applies a dispatch product record to stock summary using bag quantity.
     * {@link DispatchProductsRecord#getQuantity()} is the primary unit (bags);
     * quintal is only used as a legacy fallback when bags were not persisted.
     */
    @Transactional
    public void updateDispatchFromRecord(DispatchProductsRecord record, LocalDateTime dateTime) {
        if (record.getProductId() == null) {
            return;
        }
        BigDecimal bagQuantity = resolveDispatchBagQuantity(record);
        if (bagQuantity == null || bagQuantity.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }
        updateDispatch(
                record.getProductId(),
                bagQuantity,
                Objects.requireNonNullElse(dateTime, LocalDateTime.now())
        );
    }

    private BigDecimal resolveDispatchBagQuantity(DispatchProductsRecord record) {
        if (record.getQuantity() != null && record.getQuantity().compareTo(BigDecimal.ZERO) != 0) {
            return record.getQuantity();
        }
        if (record.getQuantityInQuintal() == null || record.getProductId() == null) {
            return null;
        }
        return productBagMappingRepo.findByIdAndDeletedFalse(record.getProductId())
                .or(() -> productBagMappingRepo.findById(record.getProductId()))
                .map(mapping -> {
                    BigDecimal bagWeight = mapping.getBagWeight() != null
                            ? BigDecimal.valueOf(mapping.getBagWeight())
                            : BigDecimal.ONE;
                    BigDecimal noPerUnit = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                    return salesSaudaHelper.getBagValueFromQuintal(record.getQuantityInQuintal(), bagWeight, noPerUnit);
                })
                .orElse(null);
    }

    /**
     * Manual adjustment (can be positive or negative)
     */
    @Transactional
    public StockStatement updateAdjustment(Long productBagMappingId, BigDecimal quantity, LocalDateTime dateTime) {
        StockStatement stock = getOrCreateStockStatement(productBagMappingId, dateTime);
        BigDecimal currentAdjustment = Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO);
        stock.setAdjustment(currentAdjustment.add(quantity));
        stock.setClosing(calculateClosingStock(stock));
        return stockStatementRepo.save(stock);
    }

    /**
     * Get stock statement for a date range
     */
    public List<StockStatementDTO> getStockStatementsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        List<StockStatement> statements = stockStatementRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate);
        return statements.stream().map(this::mapToDTO).toList();
    }

    /**
     * Get stock statement for a specific product
     */
    public List<StockStatementDTO> getStockStatementsByProduct(Long productBagMappingId) {
        List<StockStatement> statements = stockStatementRepo
                .findAllByProductBagMappingIdAndDeletedFalseOrderByCreatedAtDesc(productBagMappingId);
        return statements.stream().map(this::mapToDTO).toList();
    }

    /**
     * Get current stock for a product
     */
    public StockStatementDTO getCurrentStock(Long productBagMappingId) {
        StockStatement stock = getOrCreateStockStatement(productBagMappingId, LocalDateTime.now());
        return mapToDTO(stock);
    }

    /**
     * Get all current stocks for all products
     */
    public List<StockStatementDTO> getAllCurrentStocks() {
        List<ProductBagMapping> allProducts = productBagMappingRepo.findAllByDeletedFalse();
        List<StockStatementDTO> currentStocks = new ArrayList<>();
        
        for (ProductBagMapping product : allProducts) {
            try {
                StockStatement stock = getOrCreateStockStatement(product.getId(), LocalDateTime.now());
                currentStocks.add(mapToDTO(stock));
            } catch (Exception e) {
                log.error("Error fetching stock for product: " + product.getId(), e);
            }
        }
        
        return currentStocks;
    }

    public RepackagingSourceStockStatementDTO getCurrentOutsourceStock(Long outsourceMainProductId) throws EntityNotFoundException {
        return outsourceProductStockService.getCurrentStock(outsourceMainProductId);
    }

    public List<RepackagingSourceStockStatementDTO> getAllCurrentOutsourceStocks() {
        return outsourceProductStockService.getAllCurrentStocks();
    }

    public List<RepackagingSourceStockStatementDTO> getOutsourceStockByProduct(Long outsourceMainProductId) throws EntityNotFoundException {
        return outsourceProductStockService.getStockByProduct(outsourceMainProductId);
    }

    /**
     * Recalculate and fix closing stock for all records in date range
     */
    @Transactional
    public void recalculateClosingStock(LocalDateTime startDate, LocalDateTime endDate) {
        List<StockStatement> statements = stockStatementRepo.findAllByCreatedAtBetweenAndDeletedFalse(startDate, endDate);
        
        for (StockStatement stock : statements) {
            stock.setClosing(calculateClosingStock(stock));
            stockStatementRepo.save(stock);
        }
    }

    /**
     * Map entity to DTO
     */
    private StockStatementDTO mapToDTO(StockStatement entity) {
        StockStatementDTO dto = modelMapper.map(entity, StockStatementDTO.class);
        
        // Calculate closing if not set
        if (dto.getClosing() == null) {
            dto.setClosing(calculateClosingStock(entity));
        }
        
        // Fetch product details
        if (entity.getProductBagMappingId() != null) {
            productBagMappingRepo.findByIdAndDeletedFalse(entity.getProductBagMappingId())
                    .ifPresent(product -> {
                        ProductBagMappingDTO productDTO = modelMapper.map(product, ProductBagMappingDTO.class);
                        dto.setProductBagMapping(productDTO);
                        
                        if (product.getProduct() != null) {
                            dto.setProductName(product.getProduct().getProductName());
                            dto.setProductSKU(product.getProduct().getProductName() + " " 
                                    + product.getBagWeight() + " KG");
                        }
                    });
        }
        
        return dto;
    }
}
