/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityNotFoundException;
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
    @Autowired
    private MassagesUtil massagesUtil;

    public BigDecimal getOpeningStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        if (wheatStockEntity.isEmpty()) {
            return BigDecimal.ZERO;
        } else {
            WheatStockEntity wheatStock = wheatStockEntity.get(0);
            return (wheatStock.getOpening() == null ? BigDecimal.ZERO : wheatStock.getOpening()).add(wheatStock.getReceived() == null ? BigDecimal.ZERO : wheatStock.getReceived()).subtract(wheatStock.getConsumed() == null ? BigDecimal.ZERO : wheatStock.getConsumed());
        }
    }

    public WheatStockSummeryDTO getWheatStockSummery(LocalDateTime requestDate, List<Long> millIds) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        Long juteBag = collectAllJuteBag(LocalDate.now().atStartOfDay());
        Long plasticBag = collectAllPlasticBag(LocalDate.now().atStartOfDay());
        return WheatStockSummeryDTO.builder()
                .wheatStock(getWheatStock(requestDate))
                .productStocks(getStockStatement(requestDate))
                .reprocessing(getReprocessing(requestDate))
                .hessianBag(juteBag)
                .hdpeBag(plasticBag)
                .build();
    }

    public ReprocessingDTO createReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findByShiftIdAndDeletedFalse(reprocessingDTO.getShiftId()).orElse(modelMapper.map(reprocessingDTO, Reprocessing.class));
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    private WheatStockEntityDTO getWheatStock(LocalDateTime requestDate) {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59));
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

    private List<StockStatementDTO> getStockStatement(LocalDateTime requestDate) {
        List<StockStatement> stockStatement = stockStatementRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59));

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

    public List<ReprocessingDTO> getReprocessing(LocalDateTime requestDate) {
        List<Reprocessing> reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59));
        return reprocessing.stream().map(this::mapFromEntity)
                .toList();
    }

    public ReprocessingDTO getReprocessingById(Long id) {
        Reprocessing reprocessing = reprocessingRepo.findById(id).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("global.reprocessing.request.not.found", null))
        );
        return mapFromEntity(reprocessing);
    }

    public ReprocessingDTO updateReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findById(reprocessingDTO.getId()).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("global.reprocessing.request.not.found", null))
        );
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    private Long collectAllJuteBag(LocalDateTime requestTime) {
        List<UnloadingReport> unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestTime, requestTime.withHour(23).withMinute(59).withSecond(59));
        return unloadingReports.stream().map(e -> (e.getJuteQuality1() == null ? 0L : e.getJuteQuality1()) + (e.getJuteQuality2() == null ? 0L : e.getJuteQuality2()) + (e.getJuteQuality3() == null ? 0L : e.getJuteQuality3())).reduce(0L, Long::sum);
    }

    private Long collectAllPlasticBag(LocalDateTime requestTime) {
        List<UnloadingReport> unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestTime, requestTime.withHour(23).withMinute(59).withSecond(59));
        return unloadingReports.stream().map(e -> (e.getPlasticBags() == null ? 0L : e.getPlasticBags())).reduce(0L, Long::sum);
    }

    private ReprocessingDTO mapFromEntity(Reprocessing reprocessing) {
        return modelMapper.map(reprocessing, ReprocessingDTO.class);
    }
}
