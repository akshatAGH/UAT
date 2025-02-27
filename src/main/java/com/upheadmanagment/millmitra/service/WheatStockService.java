/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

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
    @Autowired
    private UnloadingReportRepo unloadingReportRepo;

    public BigDecimal getOpeningStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        if (wheatStockEntity.isEmpty()) {
            return BigDecimal.ZERO;
        } else {
            WheatStockEntity wheatStock = wheatStockEntity.get(0);
            return (wheatStock.getOpening() == null ? BigDecimal.ZERO : wheatStock.getOpening()).add(wheatStock.getReceived() == null ? BigDecimal.ZERO : wheatStock.getReceived()).subtract(wheatStock.getConsumed() == null ? BigDecimal.ZERO : wheatStock.getConsumed());
        }
    }

    public WheatStockSummeryDTO getWheatStockSummery() {
        Long juteBag = collectAllJuteBag(LocalDate.now().atStartOfDay());
        Long plasticBag = collectAllPlasticBag(LocalDate.now().atStartOfDay());
        return WheatStockSummeryDTO.builder()
                .wheatStock(getWheatStock())
                .productStocks(getStockStatement())
                .reprocessing(getReprocessing())
                .hessianBag(juteBag)
                .hdpeBag(plasticBag)
                .build();
    }

    // TODO : Controller Missing
    public ReprocessingDTO createReprocessing(ReprocessingDTO reprocessingDTO) throws AppException {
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

    private WheatStockEntityDTO getWheatStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        WheatStockEntityDTO wheatStockEntityDTO = new WheatStockEntityDTO();
        if (wheatStockEntity.isEmpty()) {
            return wheatStockEntityDTO;
        } else {
            wheatStockEntityDTO = modelMapper.map(wheatStockEntity.get(0), WheatStockEntityDTO.class);
            wheatStockEntityDTO.setTotal(
                    Objects.requireNonNullElse(wheatStockEntityDTO.getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(wheatStockEntityDTO.getReceived(), BigDecimal.ZERO))
            );
            wheatStockEntityDTO.setClosing(
                    wheatStockEntityDTO.getTotal().subtract(Objects.requireNonNullElse(wheatStockEntityDTO.getConsumed(), BigDecimal.ZERO))
            );
        }
        return wheatStockEntityDTO;
    }

    private List<StockStatementDTO> getStockStatement() {
        List<StockStatement> stockStatement = stockStatementRepo.findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now());

        return stockStatement.stream().map(stock -> {
            StockStatementDTO stockStatementDTO = modelMapper.map(stock, StockStatementDTO.class);
            stockStatementDTO.setProductBagMappingId(stock.getProductBagMappingId());
            ProductBagMapping productBagMapping = productBagMappingRepo.findById(stock.getProductBagMappingId()).orElse(null);
            stockStatementDTO.setProductBagMapping(
                    modelMapper.map(productBagMapping, ProductBagMappingDTO.class)
            );
            stockStatementDTO.setClosing(
                    Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO))
                            .subtract(Objects.requireNonNullElse(stock.getConsumption(), BigDecimal.ZERO))
            );
            return stockStatementDTO;
        }).toList();
    }

    private ReprocessingDTO getReprocessing() {
        List<Reprocessing> reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now());
        BigDecimal totalAmount = reprocessing.stream().map(Reprocessing::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return ReprocessingDTO.builder()
                .totalAmount(totalAmount)
                .consumed(totalAmount)
                .totalAmount(totalAmount)
                .build();
    }

    private Long collectAllJuteBag(LocalDateTime requestTime) {
        List<UnloadingReport> unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestTime, requestTime.withHour(23).withMinute(59).withSecond(59));
        return unloadingReports.stream().map(e -> (e.getJuteQuality1() == null ? 0L : e.getJuteQuality1()) + (e.getJuteQuality2() == null ? 0L : e.getJuteQuality2()) + (e.getJuteQuality3() == null ? 0L : e.getJuteQuality3())).reduce(0L, Long::sum);
    }

    private Long collectAllPlasticBag(LocalDateTime requestTime) {
        List<UnloadingReport> unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestTime, requestTime.withHour(23).withMinute(59).withSecond(59));
        return unloadingReports.stream().map(e -> (e.getPlasticBags() == null ? 0L : e.getPlasticBags())).reduce(0L, Long::sum);
    }
}
