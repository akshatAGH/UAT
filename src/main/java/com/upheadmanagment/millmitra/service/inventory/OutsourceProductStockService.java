/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.request_response.inventory.RepackagingSourceStockStatementDTO;
import com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement;
import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.RepackagingSourceStockStatementRepo;
import com.upheadmanagment.millmitra.repository.setting.OutsourceMainProductRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OutsourceProductStockService extends BaseService {

    private final RepackagingSourceStockStatementRepo repackagingSourceStockStatementRepo;
    private final OutsourceMainProductRepo outsourceMainProductRepo;
    private final MassagesUtil massagesUtil;

    @Transactional
    public RepackagingSourceStockStatement updatePurchaseInward(Long outsourceMainProductId,
                                                                BigDecimal quantity,
                                                                LocalDateTime dateTime) throws EntityNotFoundException {
        if (outsourceMainProductId == null || quantity == null || BigDecimal.ZERO.compareTo(quantity) == 0) {
            return null;
        }
        validateOutsourceProduct(outsourceMainProductId);
        LocalDateTime eventTime = Objects.requireNonNullElse(dateTime, LocalDateTime.now());
        RepackagingSourceStockStatement stock = getOrCreateStockStatement(outsourceMainProductId, null, eventTime);
        BigDecimal current = Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO);
        stock.setProduction(current.add(quantity));
        return repackagingSourceStockStatementRepo.save(stock);
    }

    @Transactional
    public RepackagingSourceStockStatement updateRepackagingConsumption(Long outsourceMainProductId,
                                                                        Long productBagMappingId,
                                                                        BigDecimal quantity,
                                                                        LocalDateTime dateTime) {
        return updateRepackagingConsumption(outsourceMainProductId, productBagMappingId, quantity, BigDecimal.ZERO, dateTime);
    }

    @Transactional
    public RepackagingSourceStockStatement updateRepackagingConsumption(Long outsourceMainProductId,
                                                                        Long productBagMappingId,
                                                                        BigDecimal usedQuantity,
                                                                        BigDecimal inventoryAdjustment,
                                                                        LocalDateTime dateTime) {
        boolean hasUsed = usedQuantity != null && BigDecimal.ZERO.compareTo(usedQuantity) != 0;
        boolean hasAdjustment = inventoryAdjustment != null && BigDecimal.ZERO.compareTo(inventoryAdjustment) != 0;
        if ((outsourceMainProductId == null && productBagMappingId == null) || (!hasUsed && !hasAdjustment)) {
            return null;
        }
        LocalDateTime eventTime = Objects.requireNonNullElse(dateTime, LocalDateTime.now());
        RepackagingSourceStockStatement stock = getOrCreateStockStatement(outsourceMainProductId, productBagMappingId, eventTime);
        if (hasUsed) {
            BigDecimal currentUsed = Objects.requireNonNullElse(stock.getDispatch(), BigDecimal.ZERO);
            stock.setDispatch(currentUsed.add(usedQuantity));
        }
        if (hasAdjustment) {
            BigDecimal currentAdjustment = Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO);
            stock.setAdjustment(currentAdjustment.add(inventoryAdjustment));
        }
        return repackagingSourceStockStatementRepo.save(stock);
    }

    public RepackagingSourceStockStatementDTO getCurrentStock(Long outsourceMainProductId) throws EntityNotFoundException {
        validateOutsourceProduct(outsourceMainProductId);
        RepackagingSourceStockStatement stock = getOrCreateStockStatement(outsourceMainProductId, null, LocalDateTime.now());
        return mapSourceStockToDTO(stock);
    }

    public List<RepackagingSourceStockStatementDTO> getAllCurrentStocks() {
        List<RepackagingSourceStockStatementDTO> response = new ArrayList<>();
        for (OutsourceMainProduct product : outsourceMainProductRepo.findAllByDeletedFalse()) {
            RepackagingSourceStockStatement stock = getOrCreateStockStatement(product.getId(), null, LocalDateTime.now());
            response.add(mapSourceStockToDTO(stock));
        }
        return response;
    }

    public List<RepackagingSourceStockStatementDTO> getStockByProduct(Long outsourceMainProductId) throws EntityNotFoundException {
        validateOutsourceProduct(outsourceMainProductId);
        return repackagingSourceStockStatementRepo.findAllByOutsourceMainProductIdAndDeletedFalseOrderByCreatedAtDesc(outsourceMainProductId)
                .stream()
                .map(this::mapSourceStockToDTO)
                .toList();
    }

    @Transactional
    public RepackagingSourceStockStatement getOrCreateStockStatement(Long outsourceMainProductId,
                                                                      Long productBagMappingId,
                                                                      LocalDateTime dateTime) {
        LocalDate stockDate = Objects.requireNonNullElse(dateTime, LocalDateTime.now()).toLocalDate();
        LocalDateTime startOfDay = stockDate.atStartOfDay();
        LocalDateTime endOfDay = stockDate.atTime(LocalTime.MAX);

        Optional<RepackagingSourceStockStatement> existing = productBagMappingId != null
                ? repackagingSourceStockStatementRepo.findFirstByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(
                productBagMappingId, startOfDay, endOfDay)
                : repackagingSourceStockStatementRepo.findFirstByOutsourceMainProductIdAndCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(
                outsourceMainProductId, startOfDay, endOfDay);

        if (existing.isPresent()) {
            return existing.get();
        }

        BigDecimal openingStock = getPreviousClosing(outsourceMainProductId, productBagMappingId, dateTime);
        RepackagingSourceStockStatement newStock = RepackagingSourceStockStatement.builder()
                .outsourceMainProductId(outsourceMainProductId)
                .productBagMappingId(productBagMappingId)
                .opening(openingStock)
                .production(BigDecimal.ZERO)
                .repackagingIn(BigDecimal.ZERO)
                .dispatch(BigDecimal.ZERO)
                .adjustment(BigDecimal.ZERO)
                .closing(openingStock)
                .build();
        return repackagingSourceStockStatementRepo.save(newStock);
    }

    private BigDecimal getPreviousClosing(Long outsourceMainProductId, Long productBagMappingId, LocalDateTime dateTime) {
        // Find the latest stock statement created ON/BEFORE the start of the requested date
        LocalDate startDate = Objects.requireNonNullElse(dateTime, LocalDateTime.now()).toLocalDate();
        LocalDateTime previousCutoff = startDate.atStartOfDay().minusNanos(1);

        Optional<RepackagingSourceStockStatement> latest = productBagMappingId != null
                ? repackagingSourceStockStatementRepo.findFirstByProductBagMappingIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(productBagMappingId, previousCutoff)
                : repackagingSourceStockStatementRepo.findFirstByOutsourceMainProductIdAndDeletedFalseAndCreatedAtLessThanEqualOrderByCreatedAtDesc(outsourceMainProductId, previousCutoff);

        if (latest.isEmpty()) {
            return BigDecimal.ZERO;
        }

        RepackagingSourceStockStatement stock = latest.get();
        if (stock.getClosing() != null) {
            return stock.getClosing();
        }

        return Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(stock.getDispatch(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO));
    }

    private void validateOutsourceProduct(Long outsourceMainProductId) throws EntityNotFoundException {
        if (outsourceMainProductId == null) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }
        if (outsourceMainProductRepo.findByIdAndDeletedFalse(outsourceMainProductId).isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("RepackagingService.OutsourceProduct.EntityNotFoundException.message", null));
        }
    }

    private RepackagingSourceStockStatementDTO mapSourceStockToDTO(RepackagingSourceStockStatement entity) {
        RepackagingSourceStockStatementDTO dto = modelMapper.map(entity, RepackagingSourceStockStatementDTO.class);
        dto.setOpeningQuantity(entity.getOpening());
        dto.setRepackedQuantity(entity.getProduction());
        dto.setUsedQuantity(entity.getDispatch());
        dto.setInventoryAdjustmentQuantity(entity.getAdjustment());
        dto.setCloseQuantity(entity.getClosing());
        if (entity.getOutsourceMainProductId() != null) {
            outsourceMainProductRepo.findByIdAndDeletedFalse(entity.getOutsourceMainProductId())
                    .ifPresent(product -> {
                        dto.setOutsourceMainProduct(mapToDTO(product));
                        if (product.getProduct() != null) {
                            dto.setProductName(product.getProduct().getProductName());
                            dto.setProductSKU(product.getProduct().getProductName() + " " + product.getBagWeight() + " KG");
                        }
                    });
        }
        if (entity.getProductBagMappingId() != null) {
            productBagMappingRepo.findByIdAndDeletedFalse(entity.getProductBagMappingId())
                    .ifPresent(product -> {
                        dto.setProductBagMapping(mapFromProductBagMapping(product));
                        if (product.getProduct() != null) {
                            dto.setProductName(product.getProduct().getProductName());
                            dto.setProductSKU(product.getProduct().getProductName() + " " + product.getBagWeight() + " KG");
                        }
                    });
        }
        return dto;
    }
}



