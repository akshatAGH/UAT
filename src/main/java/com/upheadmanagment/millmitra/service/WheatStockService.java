/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.Reprocessing;
import com.upheadmanagment.millmitra.entity.StockStatement;
import com.upheadmanagment.millmitra.entity.WheatStockEntity;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.ReprocessingRepo;
import com.upheadmanagment.millmitra.repository.StockStatementRepo;
import com.upheadmanagment.millmitra.repository.WheatStockRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class WheatStockService {

    @Autowired
    private WheatStockRepo wheatStockRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StockStatementRepo stockStatementRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ReprocessingRepo reprocessingRepo;

    public BigDecimal getOpeningStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        if (wheatStockEntity.isEmpty()) {
            return BigDecimal.ZERO;
        } else {
            return wheatStockEntity.get(0).getOpening().add(wheatStockEntity.get(0).getReceived()).subtract(wheatStockEntity.get(0).getConsumed());
        }
    }

    public WheatStockSummeryDTO getWheatStockSummery() {
        return WheatStockSummeryDTO.builder()
                .wheatStock(getWheatStock())
                .productStocks(getStockStatement())
                .reprocessing(getReprocessing())
                .build();
    }

    private WheatStockEntityDTO getWheatStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        return modelMapper.map(wheatStockEntity.get(0), WheatStockEntityDTO.class);
    }

    private List<StockStatementDTO> getStockStatement() {
        List<StockStatement> stockStatement = stockStatementRepo.findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now());

        return stockStatement.stream().map(stock -> {
            StockStatementDTO stockStatementDTO1 = modelMapper.map(stock, StockStatementDTO.class);
            stockStatementDTO1.setProductBagMappingId(stock.getProductBagMappingId());
            ProductBagMapping productBagMapping = productBagMappingRepo.findById(stock.getProductBagMappingId()).orElse(null);
            stockStatementDTO1.setProductBagMapping(
                    modelMapper.map(productBagMapping, ProductBagMappingDTO.class)
            );
            return stockStatementDTO1;
        }).toList();
    }

    private ReprocessingDTO getReprocessing() {
        List<Reprocessing> reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now());
        BigDecimal totalAmount = reprocessing.stream().map(Reprocessing::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return ReprocessingDTO.builder()
                .totalAmount(totalAmount)
                .closing(totalAmount)
                .productBagMappingId(null)
                .opening(null)
                .sales(null)
                .amount(null)
                .build();
    }

    private ReprocessingDTO createReprocessing(ReprocessingDTO reprocessingDTO) throws AppException {
        ProductBagMapping productBagMapping = productBagMappingRepo.findById(reprocessingDTO.getProductBagMappingId()).orElseThrow(() -> new AppException("Product Bag Mapping not found"));
        if (productBagMappingRepo.findByCreatedAtBetweenAndProduct_IdAndDeletedFalse(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now(), productBagMapping.getProduct().getId()).isEmpty()) {
            throw new AppException("Product Bag Mapping not found");
        }
        Reprocessing reprocessing = modelMapper.map(reprocessingDTO, Reprocessing.class);
        reprocessing = reprocessingRepo.save(reprocessing);
        ReprocessingDTO reprocessingDTO1 = modelMapper.map(reprocessing, ReprocessingDTO.class);
        reprocessingDTO1.setProductBagMapping(
                modelMapper.map(productBagMapping, ProductBagMappingDTO.class)
        );
        return reprocessingDTO1;
    }

}
