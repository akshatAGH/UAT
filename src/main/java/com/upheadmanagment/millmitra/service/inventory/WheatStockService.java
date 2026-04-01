/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.inventory.StockStatementDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.WheatStockEntityDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.WheatStockSummeryDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.ReprocessingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.inventory.StockStatement;
import com.upheadmanagment.millmitra.entity.inventory.WheatStockEntity;
import com.upheadmanagment.millmitra.entity.inward.UnloadingReport;
import com.upheadmanagment.millmitra.entity.production.Reprocessing;
import com.upheadmanagment.millmitra.repository.inventory.StockStatementRepo;
import com.upheadmanagment.millmitra.repository.inventory.WheatStockRepo;
import com.upheadmanagment.millmitra.repository.inward.UnloadingReportRepo;
import com.upheadmanagment.millmitra.repository.production.ReprocessingRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityNotFoundException;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
public class WheatStockService extends BaseService {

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

    /**
     * Retrieves a summary of wheat stock for the specified date and mills.
     * <p>
     * This method calculates the wheat stock summary, including wheat stock details,
     * product stock statements, reprocessing data, and bag counts (jute and plastic bags).
     * It fetches unloading reports based on the provided date and mill IDs, processes
     * the data, and constructs a summary DTO.
     *
     * @param requestDate the date for which the wheat stock summary is requested; if null, the current date is used
     * @param millIds     the list of mill IDs to filter the data; if null, data for all mills is considered
     * @return a {@link WheatStockSummeryDTO} containing the wheat stock summary
     * @throws JsonProcessingException if an error occurs while processing JSON data
     */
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

    /**
     * Creates or updates a reprocessing entry based on the provided DTO.
     * <p>
     * This method checks if a reprocessing entry already exists for the given shift ID.
     * If it does, it updates the existing entry; otherwise, it creates a new one.
     *
     * @param reprocessingDTO the DTO containing reprocessing data
     * @return the created or updated ReprocessingDTO
     */
    public ReprocessingDTO createReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findByShiftIdAndDeletedFalse(reprocessingDTO.getShiftId()).orElse(modelMapper.map(reprocessingDTO, Reprocessing.class));
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    /**
     * Retrieves the wheat stock for the specified date and mills.
     * <p>
     * This method fetches the wheat stock data from the repository based on the provided date and mill IDs.
     *
     * @param requestDate the date for which the wheat stock is requested; if null, the current date is used
     * @param millIds     the list of mill IDs to filter the data; if null, data for all mills is considered
     * @return a {@link WheatStockEntityDTO} containing the wheat stock details
     * @throws JsonProcessingException if an error occurs while processing JSON data
     */
    public WheatStockEntityDTO getWheatStock(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        List<WheatStockEntity> wheatStockEntity;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalseAndMillIdIn(requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        } else {
            wheatStockEntity = wheatStockRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.toLocalDate().atStartOfDay(), requestDate.withHour(23).withMinute(59).withSecond(59));
        }
        WheatStockEntityDTO wheatStockEntityDTO = new WheatStockEntityDTO();
        if (wheatStockEntity.isEmpty()) {
            List<WheatStockEntity> wheatStockEntityList;
            if (Objects.nonNull(millIds)) {
                String millJson = objectMapper.writeValueAsString(millIds);
                wheatStockEntityList = wheatStockRepo.findAllByOrderByCreatedAtDescAndMillIdIn(millJson);
            } else {
                wheatStockEntityList = wheatStockRepo.findAllByOrderByCreatedAtDesc();
            }
            if (wheatStockEntityList.isEmpty()) {
                return new WheatStockEntityDTO();
            } else {
                WheatStockEntity wheatStock = wheatStockEntityList.get(0);
                return WheatStockEntityDTO.builder()
                        .opening((wheatStock.getOpening() == null ? BigDecimal.ZERO : wheatStock.getOpening()).add(wheatStock.getReceived() == null ? BigDecimal.ZERO : wheatStock.getReceived()).subtract(wheatStock.getConsumed() == null ? BigDecimal.ZERO : wheatStock.getConsumed()))
                        .received(Objects.requireNonNullElse(wheatStock.getReceived(), BigDecimal.ZERO))
                        .consumed(Objects.requireNonNullElse(wheatStock.getConsumed(), BigDecimal.ZERO))
                        .total(
                                Objects.requireNonNullElse(wheatStock.getOpening(), BigDecimal.ZERO)
                                        .add(Objects.requireNonNullElse(wheatStock.getReceived(), BigDecimal.ZERO))
                        )
                        .build();
            }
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

    /**
     * Retrieves the stock statement for the specified date and mills.
     * <p>
     * This method fetches the stock statement data from the repository based on the provided date and mill IDs.
     *
     * @param requestDate the date for which the stock statement is requested; if null, the current date is used
     * @param millIds     the list of mill IDs to filter the data; if null, data for all mills is considered
     * @return a list of {@link StockStatementDTO} containing the stock statements
     */
    private List<StockStatementDTO> getStockStatement(LocalDateTime requestDate, List<Long> millIds) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        List<ProductBagMappingDTO> productBagMappingDTO = productBagMappingRepo.findAllByDeletedFalse().stream().map(super::mapFromProductBagMapping).toList();
        Map<Long, StockStatement> latestStockMap = stockStatementRepo.findLatestStockStatementsForAllProductsByDate(requestDate.withHour(23).withMinute(59).withSecond(59)).stream()
                .collect(Collectors.toMap(StockStatement::getProductBagMappingId, stockStatement -> stockStatement));
        return productBagMappingDTO.stream().map(
                productBagMapping -> {
                    Optional<StockStatement> optional = latestStockMap.containsKey(productBagMapping.getId()) ?
                            Optional.ofNullable(latestStockMap.get(productBagMapping.getId())) :
                            Optional.empty();

                    AtomicReference<StockStatementDTO> stockStatementDTO = new AtomicReference<>(StockStatementDTO.builder()
                            .opening(BigDecimal.ZERO)
                            .production(BigDecimal.ZERO)
                            .repackagingIn(BigDecimal.ZERO)
                            .adjustment(BigDecimal.ZERO)
                            .dispatch(BigDecimal.ZERO)
                            .build());

                    optional.ifPresent(stockStatement ->
                            stockStatementDTO.set(modelMapper.map(stockStatement, StockStatementDTO.class))
                    );

                    stockStatementDTO.get().setProductBagMappingId(productBagMapping.getId());
                    stockStatementDTO.get().setProductBagMapping(productBagMapping);
                    stockStatementDTO.get().setClosing(
                            Objects.requireNonNullElse(stockStatementDTO.get().getOpening(), BigDecimal.ZERO)
                                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getProduction(), BigDecimal.ZERO))
                                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getRepackagingIn(), BigDecimal.ZERO))
                                    .subtract(Objects.requireNonNullElse(stockStatementDTO.get().getDispatch(), BigDecimal.ZERO))
                                    .add(Objects.requireNonNullElse(stockStatementDTO.get().getAdjustment(), BigDecimal.ZERO))
                    );
                    stockStatementDTO.get().setProductName(productBagMapping.getProductSKU());
                    stockStatementDTO.get().setProductSKU(productBagMapping.getProductSKU());
                    return stockStatementDTO.get();
                }).toList();
    }

    /**
     * Retrieves the reprocessing data for the specified date and mills.
     * <p>
     * This method fetches the reprocessing data from the repository based on the provided date and mill IDs.
     *
     * @param requestDate the date for which the reprocessing data is requested; if null, the current date is used
     * @param millIds     the list of mill IDs to filter the data; if null, data for all mills is considered
     * @return a list of {@link ReprocessingDTO} containing the reprocessing data
     * @throws JsonProcessingException if an error occurs while processing JSON data
     */
    public List<ReprocessingDTO> getReprocessing(LocalDateTime requestDate, List<Long> millIds) throws JsonProcessingException {
        List<Reprocessing> reprocessing;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59), millJson);
        } else {
            reprocessing = reprocessingRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.withHour(0).withMinute(0).withSecond(0), requestDate.withHour(23).withMinute(59).withSecond(59));
        }
        return reprocessing.stream().map(this::mapFromEntity)
                .toList();
    }

    /**
     * Retrieves a reprocessing entry by its ID.
     * <p>
     * This method fetches the reprocessing entry from the repository based on the provided ID.
     *
     * @param id the ID of the reprocessing entry
     * @return a {@link ReprocessingDTO} containing the reprocessing data
     */
    public ReprocessingDTO getReprocessingById(Long id) {
        Reprocessing reprocessing = reprocessingRepo.findById(id).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("global.reprocessing.request.not.found", null))
        );
        return mapFromEntity(reprocessing);
    }

    /**
     * Updates an existing reprocessing entry based on the provided DTO.
     * <p>
     * This method updates the remarks of the specified reprocessing entry.
     *
     * @param reprocessingDTO the DTO containing updated reprocessing data
     * @return the updated ReprocessingDTO
     */
    public ReprocessingDTO updateReprocessing(ReprocessingDTO reprocessingDTO) {
        Reprocessing reprocessing = reprocessingRepo.findById(reprocessingDTO.getId()).orElseThrow(
                () -> new EntityNotFoundException(massagesUtil.languageProcess("global.reprocessing.request.not.found", null))
        );
        PartialUpdateUtil.updateIfNotNull(reprocessingDTO.getRemarks(), reprocessing::setRemarks);
        reprocessing = reprocessingRepo.save(reprocessing);
        return mapFromEntity(reprocessing);
    }

    /**
     * Collects the total number of jute bags from the unloading reports.
     * <p>
     * This method sums up the jute quality values from the unloading reports.
     *
     * @param unloadingReports the list of unloading reports
     * @return the total number of jute bags
     */
    private Long collectAllJuteBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream().map(e -> (e.getJuteQuality1() == null ? 0L : e.getJuteQuality1()) + (e.getJuteQuality2() == null ? 0L : e.getJuteQuality2()) + (e.getJuteQuality3() == null ? 0L : e.getJuteQuality3())).reduce(0L, Long::sum);
    }

    /**
     * Collects the total number of plastic bags from the unloading reports.
     * <p>
     * This method sums up the plastic bags values from the unloading reports.
     *
     * @param unloadingReports the list of unloading reports
     * @return the total number of plastic bags
     */
    private Long collectAllPlasticBag(List<UnloadingReport> unloadingReports) {
        return unloadingReports.stream().map(e -> (e.getPlasticBags() == null ? 0L : e.getPlasticBags())).reduce(0L, Long::sum);
    }

    /**
     * Maps a Reprocessing entity to a ReprocessingDTO.
     *
     * @param reprocessing the Reprocessing entity to map
     * @return the mapped ReprocessingDTO
     */
    private ReprocessingDTO mapFromEntity(Reprocessing reprocessing) {
        return modelMapper.map(reprocessing, ReprocessingDTO.class);
    }
}
