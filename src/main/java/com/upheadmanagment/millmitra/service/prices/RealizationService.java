/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.prices.RealizationDTO;
import com.upheadmanagment.millmitra.entity.prices.DailyWheatPrice;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.prices.Realization;
import com.upheadmanagment.millmitra.enums.sales.MillType;
import com.upheadmanagment.millmitra.enums.sales.RealizationName;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.DailyWheatPriceRepo;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.prices.OtherExpenseRepo;
import com.upheadmanagment.millmitra.repository.prices.RealizationRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * RealizationService
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealizationService extends BaseService {

    private final RealizationRepo realizationRepo;
    private final ExMillPriceRepo exMillPriceRepo;
    private final DailyWheatPriceRepo dailyWheatPriceRepo;
    private final MassagesUtil massagesUtil;
    private final OtherExpenseRepo otherExpenseRepo;

    /**
     * Sync all realizations for a specific mill.
     * This method recalculates REALIZATION_FROM_TRADING and REALIZATION_FROM_MOISTURE_GAIN
     * values based on current data from dependent tables (ExMillPrice, DailyWheatPrice, OtherExpense).
     *
     * @param millId The mill ID for which to sync realizations.
     */
    @Async
    @Transactional
    public void syncRealizationsForMill(Long millId) {
        if (millId == null) {
            log.warn("Cannot sync realizations: millId is null");
            return;
        }

        log.info("Starting realization sync for mill ID: {}", millId);

        // Sync for both mill types
        syncRealizationByType(millId, MillType.FLOUR_MILL);
        syncRealizationByType(millId, MillType.PESA_MILL);

        log.info("Completed realization sync for mill ID: {}", millId);
    }

    /**
     * Sync realizations for a specific mill and type.
     *
     * @param millId The mill ID.
     * @param type   The mill type (FLOUR_MILL or PESA_MILL).
     */
    @Transactional
    public void syncRealizationByType(Long millId, MillType type) {
        // Sync REALIZATION_FROM_TRADING
        syncRealizationFromTrading(millId, type);

        // Sync REALIZATION_FROM_MOISTURE_GAIN
        syncRealizationFromMoistureGain(millId, type);
    }

    /**
     * Sync REALIZATION_FROM_TRADING for a specific mill and type.
     * Recalculates the value based on ExMillPrice, DailyWheatPrice, and OtherExpense.
     *
     * @param millId The mill ID.
     * @param type   The mill type.
     */
    @Transactional
    public void syncRealizationFromTrading(Long millId, MillType type) {
        try {
            realizationRepo.findByNameAndTypeAndMillIdAndDeletedFalse(
                    RealizationName.REALIZATION_FROM_TRADING, type, millId
            ).ifPresent(realization -> {
                BigDecimal newValue = calculateRealizationFromTrading(type, millId);
                if (!newValue.equals(realization.getValue())) {
                    realization.setValue(newValue);
                    realizationRepo.save(realization);
                    log.info("Updated REALIZATION_FROM_TRADING for mill {} type {}: {}", millId, type, newValue);
                }
            });
        } catch (Exception e) {
            log.error("Error syncing REALIZATION_FROM_TRADING for mill {} type {}: {}", millId, type, e.getMessage());
        }
    }

    /**
     * Sync REALIZATION_FROM_MOISTURE_GAIN for a specific mill and type.
     * Recalculates the value based on DailyWheatPrice and paramValue.
     *
     * @param millId The mill ID.
     * @param type   The mill type.
     */
    @Transactional
    public void syncRealizationFromMoistureGain(Long millId, MillType type) {
        try {
            realizationRepo.findByNameAndTypeAndMillIdAndDeletedFalse(
                    RealizationName.REALIZATION_FROM_MOISTURE_GAIN, type, millId
            ).ifPresent(realization -> {
                if (realization.getParamValue() != null) {
                    BigDecimal newValue = calculateRealizationFromMoistureGain(type, millId, realization.getParamValue());
                    if (!newValue.equals(realization.getValue())) {
                        realization.setValue(newValue);
                        realizationRepo.save(realization);
                        log.info("Updated REALIZATION_FROM_MOISTURE_GAIN for mill {} type {}: {}", millId, type, newValue);
                    }
                }
            });
        } catch (Exception e) {
            log.error("Error syncing REALIZATION_FROM_MOISTURE_GAIN for mill {} type {}: {}", millId, type, e.getMessage());
        }
    }

    /**
     * Sync all realizations across all mills.
     * This is useful for batch sync operations.
     */
    @Async
    @Transactional
    public void syncAllRealizations() {
        log.info("Starting sync for all realizations");

        List<Realization> allRealizations = realizationRepo.findAllByDeletedFalse();

        // Get unique mill IDs
        List<Long> millIds = allRealizations.stream()
                .map(Realization::getMillId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        for (Long millId : millIds) {
            syncRealizationsForMill(millId);
        }

        log.info("Completed sync for all realizations");
    }

    /**
     * Sync realizations when ExMillPrice data changes.
     * Called from ExMillPriceBookService after save/update/delete operations.
     *
     * @param millId The affected mill ID.
     */
    @Async
    @Transactional
    public void onExMillPriceChange(Long millId) {
        log.info("ExMillPrice changed for mill {}, triggering realization sync", millId);
        syncRealizationsForMill(millId);
    }

    /**
     * Sync realizations when DailyWheatPrice data changes.
     * Called from DailyWheatPriceService after save/update/delete operations.
     *
     * @param millId The affected mill ID.
     */
    @Async
    @Transactional
    public void onDailyWheatPriceChange(Long millId) {
        log.info("DailyWheatPrice changed for mill {}, triggering realization sync", millId);
        syncRealizationsForMill(millId);
    }

    /**
     * Sync realizations when OtherExpense data changes.
     * Called from OtherExpenseService after save/update/delete operations.
     *
     * @param millId The affected mill ID.
     */
    @Async
    @Transactional
    public void onOtherExpenseChange(Long millId) {
        log.info("OtherExpense changed for mill {}, triggering realization sync", millId);
        syncRealizationsForMill(millId);
    }

    /**
     * Get all realizations grouped by mill type.
     */
    public Map<MillType, List<RealizationDTO>> getAllGrouped(Long millId) {
        List<Realization> realizations;
        if (millId != null) {
            realizations = realizationRepo.findAllByMillIdAndDeletedFalse(millId);
        } else {
            realizations = realizationRepo.findAllByDeletedFalse();
        }
        return realizations.stream()
                .map(this::mapToDTO)
                .collect(Collectors.groupingBy(RealizationDTO::getType));
    }

    /**
     * Get realization by ID.
     */
    public RealizationDTO getById(Long id) throws EntityNotFoundException {
        Realization entity = realizationRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));
        return mapToDTO(entity);
    }

    /**
     * Create a new realization.
     */
    @Transactional
    public RealizationDTO create(RealizationDTO dto) throws InvalidArgumentException {
        if (dto.getName() == null) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("realization.nameRequired", null));
        }

        if (dto.getType() == null) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("realization.typeRequired", null));
        }

        // Check for duplicate
        if (dto.getMillId() != null) {
            if (realizationRepo.existsByNameAndTypeAndMillIdAndDeletedFalse(
                    dto.getName(), dto.getType(), dto.getMillId())) {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("realization.duplicate", null));
            }
        } else {
            if (realizationRepo.existsByNameAndTypeAndDeletedFalse(dto.getName(), dto.getType())) {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("realization.duplicate", null));
            }
        }

        if (dto.getName().equals(RealizationName.REALIZATION_FROM_TRADING) && dto.getValue() == null) {
            BigDecimal calculatedValue = calculateRealizationFromTrading(dto.getType(), dto.getMillId());
            dto.setValue(calculatedValue);
        }

        if (dto.getName().equals(RealizationName.REALIZATION_FROM_MOISTURE_GAIN) && dto.getValue() == null) {
            BigDecimal calculatedValue = calculateRealizationFromMoistureGain(dto.getType(), dto.getMillId(), dto.getParamValue());
            dto.setValue(calculatedValue);
        }

        Realization entity = modelMapper.map(dto, Realization.class);
        entity = realizationRepo.save(entity);
        return mapToDTO(entity);
    }

    /**
     * Update a realization.
     */
    @Transactional
    public RealizationDTO update(RealizationDTO dto) throws EntityNotFoundException {
        if (dto.getId() == null) {
            throw new EntityNotFoundException(
                    massagesUtil.languageProcess("global.entity.notFound.message", null));
        }

        Realization entity = realizationRepo.findByIdAndDeletedFalse(dto.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));


        if (dto.getName().equals(RealizationName.REALIZATION_FROM_TRADING) && dto.getValue() == null) {
            BigDecimal calculatedValue = calculateRealizationFromTrading(dto.getType(), dto.getMillId());
            dto.setValue(calculatedValue);
        }
        if (Objects.nonNull(dto.getParamValue()) && !dto.getParamValue().equals(entity.getParamValue())) {
            if (dto.getName().equals(RealizationName.REALIZATION_FROM_MOISTURE_GAIN) && dto.getValue() == null) {
                BigDecimal calculatedValue = calculateRealizationFromMoistureGain(dto.getType(), dto.getMillId(), dto.getParamValue());
                dto.setValue(calculatedValue);
            }
        }

        PartialUpdateUtil.updateIfNotNull(dto.getName(), entity::setName);
        PartialUpdateUtil.updateIfNotNull(dto.getType(), entity::setType);
        PartialUpdateUtil.updateIfNotNull(dto.getValue(), entity::setValue);
        PartialUpdateUtil.updateIfNotNull(dto.getParamValue(), entity::setParamValue);
        PartialUpdateUtil.updateIfNotNull(dto.getMillId(), entity::setMillId);


        entity = realizationRepo.save(entity);
        return mapToDTO(entity);
    }

    /**
     * Delete a realization (soft delete).
     */
    @Transactional
    public void delete(Long id) throws EntityNotFoundException {
        Realization entity = realizationRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        entity.setDeleted(true);
        realizationRepo.save(entity);
    }

    /**
     * Batch update realizations (only updates existing items, requires ID).
     */
    @Transactional
    public List<RealizationDTO> batchUpdate(List<RealizationDTO> realizations) {
        return realizations.stream().map(dto -> {
            try {
                if (dto.getId() == null) {
                    // Skip items without ID in batch update
                    return null;
                }
                return update(dto);
            } catch (Exception e) {
                log.info("Error updating realization ID {}: ", dto.getId(), e);
                // Skip failed items, log error
                return null;
            }
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    /**
     * Get the latest available wheat price per quintal for a mill.
     * First tries today's price; if not found, falls back to the most recent entry.
     */
    private BigDecimal getLatestWheatPricePerQuintal(Long millId) {
        // Try today first
        Optional<DailyWheatPrice> todayPrice = dailyWheatPriceRepo
                .findByPriceDateAndMillIdAndDeletedFalse(LocalDate.now(), millId);
        if (todayPrice.isPresent() && todayPrice.get().getPricePerQuintal() != null) {
            return todayPrice.get().getPricePerQuintal();
        }
        // Fall back to most recent available price
        List<DailyWheatPrice> latestPrices = dailyWheatPriceRepo
                .findAllByMillIdAndDeletedFalseOrderByPriceDateDesc(millId);
        if (!latestPrices.isEmpty() && latestPrices.get(0).getPricePerQuintal() != null) {
            return latestPrices.get(0).getPricePerQuintal();
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal calculateRealizationFromTrading(MillType type, Long millId) {
        CompletableFuture<BigDecimal> futureTotalRealization = CompletableFuture.supplyAsync(() -> {
            BigDecimal total = BigDecimal.ZERO;
            List<ExMillPrice> exMillPrices;
            if (type.equals(MillType.FLOUR_MILL))
                exMillPrices = exMillPriceRepo.findAllByChakkiProductPrice(millId, false);
            else
                exMillPrices = exMillPriceRepo.findAllByChakkiProductPrice(millId, true);

            for (ExMillPrice exMillPrice : exMillPrices) {
                BigDecimal realizationValue = exMillPrice.getUnitPricePerQuintal()
                        .multiply(Objects.requireNonNullElse(exMillPrice.getExtraction(), BigDecimal.ZERO))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                total = total.add(realizationValue);
            }
            return total;
        });
        CompletableFuture<BigDecimal> futureWheatPrice = CompletableFuture.supplyAsync(
                () -> getLatestWheatPricePerQuintal(millId));
        CompletableFuture<BigDecimal> futureTotalExpenses = CompletableFuture.supplyAsync(() -> {
            BigDecimal totalExpenses;
            if (type.equals(MillType.FLOUR_MILL))
                totalExpenses = otherExpenseRepo.findAllByTypeInAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(List.of(MillType.FLOUR_MILL, MillType.COMMON), millId)
                        .stream()
                        .map(expense -> Objects.requireNonNullElse(expense.getPerQtlBulk(), BigDecimal.ZERO))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            else
                totalExpenses = otherExpenseRepo.findAllByTypeInAndMillIdAndDeletedFalseOrderByDisplayOrderAsc(List.of(MillType.PESA_MILL, MillType.COMMON), millId)
                        .stream()
                        .map(expense -> Objects.requireNonNullElse(expense.getPerQtlBulk(), BigDecimal.ZERO))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            return totalExpenses;
        });

        CompletableFuture.allOf(futureTotalRealization, futureWheatPrice, futureTotalExpenses).join();
        BigDecimal totalRealization = futureTotalRealization.join();
        BigDecimal wheatPrice = futureWheatPrice.join();
        BigDecimal totalExpenses = futureTotalExpenses.join();
        log.info("Total Realization: {}, Wheat Price: {}, Total Expenses: {}", totalRealization, wheatPrice, totalExpenses);
        return totalRealization.subtract(wheatPrice).subtract(totalExpenses);
    }

    private BigDecimal calculateRealizationFromMoistureGain(MillType type, Long millId, BigDecimal paramValue) {
        if (paramValue == null || paramValue.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal wheatPrice = getLatestWheatPricePerQuintal(millId);
        return wheatPrice
                .multiply(paramValue)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

}

