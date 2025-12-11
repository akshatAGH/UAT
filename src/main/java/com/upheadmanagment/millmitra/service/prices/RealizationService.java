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
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * RealizationService
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
@Service
@RequiredArgsConstructor
public class RealizationService extends BaseService {

    private final RealizationRepo realizationRepo;
    private final ExMillPriceRepo exMillPriceRepo;
    private final DailyWheatPriceRepo dailyWheatPriceRepo;
    private final MassagesUtil massagesUtil;
    private final OtherExpenseRepo otherExpenseRepo;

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
        if (!dto.getParamValue().equals(entity.getParamValue())) {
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
                // Skip failed items, log error
                return null;
            }
        }).filter(Objects::nonNull).collect(Collectors.toList());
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
                        .multiply(exMillPrice.getExtraction())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                total = total.add(realizationValue);
            }
            return total;
        });
        CompletableFuture<BigDecimal> futureWheatPrice = CompletableFuture.supplyAsync(() -> {
            BigDecimal wheatPrice = dailyWheatPriceRepo.findByPriceDateAndMillIdAndDeletedFalse(LocalDate.now(), millId)
                    .orElse(DailyWheatPrice.builder().build())
                    .getPricePerQuintal();
            return wheatPrice != null ? wheatPrice : BigDecimal.ZERO;
        });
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
        return totalRealization.subtract(wheatPrice).subtract(totalExpenses);
    }

    private BigDecimal calculateRealizationFromMoistureGain(MillType type, Long millId, BigDecimal paramValue) {
        BigDecimal wheatPrice = dailyWheatPriceRepo.findByPriceDateAndMillIdAndDeletedFalse(LocalDate.now(), millId)
                .orElse(DailyWheatPrice.builder().build())
                .getPricePerQuintal();
        return Objects.requireNonNullElse(wheatPrice, BigDecimal.ZERO)
                .multiply(paramValue)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

}

