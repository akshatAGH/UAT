/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityNotFoundException;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
    @Autowired
    private ObjectMapper objectMapper;

    public BigDecimal getOpeningStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        if (wheatStockEntity.isEmpty()) {
            return BigDecimal.ZERO;
        } else {
            WheatStockEntity wheatStock = wheatStockEntity.get(0);
            return (wheatStock.getOpening() == null ? BigDecimal.ZERO : wheatStock.getOpening()).add(wheatStock.getReceived() == null ? BigDecimal.ZERO : wheatStock.getReceived()).subtract(wheatStock.getConsumed() == null ? BigDecimal.ZERO : wheatStock.getConsumed());
        }
    }

    public WheatStockSummeryDTO getWheatStockSummery(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<UnloadingReport> unloadingReports;
        if (Objects.isNull(millIds)) {
            unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate, requestDate.withHour(23).withMinute(59).withSecond(59));
        } else {
            String millJson = objectMapper.writeValueAsString(millIds);
            unloadingReports = unloadingReportRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(requestDate, requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        }
        Long juteBag = collectAllJuteBag(unloadingReports);
        Long plasticBag = collectAllPlasticBag(unloadingReports);
        return WheatStockSummeryDTO.builder()
                .wheatStock(getWheatStock(requestDate, millIds))
                .productStocks(getStockStatement(requestDate, millIds))
                .reprocessing(getReprocessing(requestDate, millIds))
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

    private WheatStockEntityDTO getWheatStock(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        List<WheatStockEntity> wheatStockEntity;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalseAndMillIdIn(requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        } else {
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59));
        }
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

    private List<StockStatementDTO> getStockStatement(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<Long> productBagMappingIds = productBagMappingRepo.findAllByDeletedFalse().stream().map(ProductBagMapping::getId).toList();
        ArrayList<StockStatement> stockStatement = new ArrayList<>();
        for (Long productBagMappingId:productBagMappingIds) {
            if (Objects.nonNull(millIds)) {
                String millJson = objectMapper.writeValueAsString(millIds);
                stockStatement.add(stockStatementRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59),productBagMappingId ,millJson).orElseGet(
                        () -> StockStatement.builder()
                                .build()
                ));
            }else {
                stockStatement.add(stockStatementRepo.findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(productBagMappingId,requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59)).orElseGet(
                        () -> StockStatement.builder()
                                .id(-1L)
                                .build()
                ));
            }
        }
        return stockStatement.stream().map(stock -> {
            StockStatementDTO stockStatementDTO = modelMapper.map(stock, StockStatementDTO.class);
            stockStatementDTO.setProductBagMappingId(stock.getProductBagMappingId());
            ProductBagMapping productBagMapping = productBagMappingRepo.findById(stock.getProductBagMappingId()).orElse(null);
            stockStatementDTO.setProductBagMapping(
                    modelMapper.map(productBagMapping, ProductBagMappingDTO.class)
            );
            if(stock.getId() == -1L) {
                stockStatementDTO.setClosing(
                        stockStatementRepo.findTop1ByProductBagMappingIdAndDeletedFalseOrderByCreatedAtDesc(stock.getProductBagMappingId()).orElseGet(
                                () -> StockStatement.builder()
                                        .build()
                        ).getOpening()
                );
            }else {
                stockStatementDTO.setClosing(
                        Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO)
                                .add(Objects.requireNonNullElse(stock.getProduction(), BigDecimal.ZERO))
                                .subtract(Objects.requireNonNullElse(stock.getConsumption(), BigDecimal.ZERO))
                );
            }
            return stockStatementDTO;
        }).toList();
    }

    public List<ReprocessingDTO> getReprocessing(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        List<Reprocessing> reprocessing ;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        }else {
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59));
        }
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

    private Long collectAllJuteBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream().map(e -> (e.getJuteQuality1() == null ? 0L : e.getJuteQuality1()) + (e.getJuteQuality2() == null ? 0L : e.getJuteQuality2()) + (e.getJuteQuality3() == null ? 0L : e.getJuteQuality3())).reduce(0L, Long::sum);
    }

    private Long collectAllPlasticBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream().map(e -> (e.getPlasticBags() == null ? 0L : e.getPlasticBags())).reduce(0L, Long::sum);
    }

    private ReprocessingDTO mapFromEntity(Reprocessing reprocessing) {
        return modelMapper.map(reprocessing, ReprocessingDTO.class);
    }
}
