/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.prices.DailyWheatPriceDTO;
import com.upheadmanagment.millmitra.entity.prices.DailyWheatPrice;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavBook;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.DailyWheatPriceRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.BhaavBookRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DailyWheatPriceService extends BaseService {

    private static final String PRICE_SOURCE_MANUAL = "MANUAL";
    private static final String PRICE_SOURCE_BHAAV_BOOK = "BHAAV_BOOK";

    @Autowired
    private DailyWheatPriceRepo dailyWheatPriceRepo;

    @Autowired
    private BhaavBookRepo bhaavBookRepo;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get wheat price for a specific date.
     * If not found, returns the latest BhaavBook price as fallback.
     */
    public DailyWheatPriceDTO getByDate(LocalDate date, Long millId) {
        // First try to find stored price for the date
        DailyWheatPrice storedPrice;
        if (millId != null) {
            storedPrice = dailyWheatPriceRepo.findByPriceDateAndMillIdAndDeletedFalse(date, millId).orElse(null);
        } else {
            storedPrice = dailyWheatPriceRepo.findByPriceDateAndDeletedFalse(date).orElse(null);
        }

        if (storedPrice != null) {
            return mapToDTO(storedPrice, false);
        }

        // Fallback: Get latest BhaavBook price
        return getLatestBhaavBookPrice(millId, true);
    }

    /**
     * Get wheat price for today.
     */
    public DailyWheatPriceDTO getToday(Long millId) {
        return getByDate(LocalDate.now(), millId);
    }

    /**
     * Get all wheat prices.
     */
    public List<DailyWheatPriceDTO> getAll(Long millId) {
        List<DailyWheatPrice> prices;
        if (millId != null) {
            prices = dailyWheatPriceRepo.findAllByMillIdAndDeletedFalseOrderByPriceDateDesc(millId);
        } else {
            prices = dailyWheatPriceRepo.findAllByDeletedFalseOrderByPriceDateDesc();
        }
        return prices.stream().map(p -> mapToDTO(p, false)).collect(Collectors.toList());
    }

    /**
     * Get wheat prices between dates.
     */
    public List<DailyWheatPriceDTO> getByDateRange(LocalDate startDate, LocalDate endDate, Long millId) {
        List<DailyWheatPrice> prices;
        if (millId != null) {
            prices = dailyWheatPriceRepo.findAllByPriceDateBetweenAndMillIdAndDeletedFalseOrderByPriceDateDesc(
                    startDate, endDate, millId);
        } else {
            prices = dailyWheatPriceRepo.findAllByPriceDateBetweenAndDeletedFalseOrderByPriceDateDesc(
                    startDate, endDate);
        }
        return prices.stream().map(p -> mapToDTO(p, false)).collect(Collectors.toList());
    }

    /**
     * Create or update wheat price for a date.
     */
    @Transactional
    public DailyWheatPriceDTO save(DailyWheatPriceDTO dto) throws InvalidArgumentException {
        if (dto.getPriceDate() == null) {
            dto.setPriceDate(LocalDate.now());
        }
        if (dto.getPricePerQuintal() == null) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("dailyWheatPrice.priceRequired", null));
        }

        // Check if price already exists for this date and mill
        DailyWheatPrice existingPrice = null;
        if (dto.getMillId() != null) {
            existingPrice = dailyWheatPriceRepo.findByPriceDateAndMillIdAndDeletedFalse(
                    dto.getPriceDate(), dto.getMillId()).orElse(null);
        }

        DailyWheatPrice entity;
        if (existingPrice != null) {
            // Update existing
            entity = existingPrice;
            entity.setPricePerQuintal(dto.getPricePerQuintal());
            entity.setPriceSource(PRICE_SOURCE_MANUAL);
            entity.setBhaavBookId(null);
        } else {
            // Create new
            entity = DailyWheatPrice.builder()
                    .priceDate(dto.getPriceDate())
                    .millId(dto.getMillId())
                    .pricePerQuintal(dto.getPricePerQuintal())
                    .priceSource(PRICE_SOURCE_MANUAL)
                    .build();
        }

        entity = dailyWheatPriceRepo.save(entity);
        return mapToDTO(entity, false);
    }

    /**
     * Update wheat price.
     */
    @Transactional
    public DailyWheatPriceDTO update(DailyWheatPriceDTO dto) throws EntityNotFoundException {
        DailyWheatPrice entity = dailyWheatPriceRepo.findByIdAndDeletedFalse(dto.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));

        PartialUpdateUtil.updateIfNotNull(dto.getPricePerQuintal(), entity::setPricePerQuintal);
        PartialUpdateUtil.updateIfNotNull(dto.getPriceDate(), entity::setPriceDate);
        PartialUpdateUtil.updateIfNotNull(dto.getMillId(), entity::setMillId);

        entity.setPriceSource(PRICE_SOURCE_MANUAL);
        entity.setBhaavBookId(null);

        entity = dailyWheatPriceRepo.save(entity);
        return mapToDTO(entity, false);
    }

    /**
     * Delete wheat price.
     */
    @Transactional
    public DailyWheatPriceDTO delete(Long id) throws EntityNotFoundException {
        DailyWheatPrice entity = dailyWheatPriceRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.entity.notFound.message", null)));
        entity.setDeleted(true);
        entity = dailyWheatPriceRepo.save(entity);
        return mapToDTO(entity, false);
    }

    /**
     * Get latest BhaavBook price as fallback.
     */
    private DailyWheatPriceDTO getLatestBhaavBookPrice(Long millId, boolean isFallback) {
        // Get the latest BhaavBook entry
        List<BhaavBook> bhaavBooks;
        if (millId != null) {
            bhaavBooks = bhaavBookRepo.findAllByMillId(millId);
        } else {
            bhaavBooks = bhaavBookRepo.findAll(
                    PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent();
        }

        if (bhaavBooks.isEmpty()) {
            // Return empty response if no BhaavBook found
            return DailyWheatPriceDTO.builder()
                    .priceDate(LocalDate.now())
                    .pricePerQuintal(BigDecimal.ZERO)
                    .priceSource("NOT_FOUND")
                    .isFallback(isFallback)
                    .build();
        }

        // Get the most recent BhaavBook
        BhaavBook latestBhaav = bhaavBooks.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .findFirst()
                .orElse(bhaavBooks.get(0));

        return DailyWheatPriceDTO.builder()
                .priceDate(LocalDate.now())
                .millId(millId)
                .pricePerQuintal(latestBhaav.getPrice())
                .priceSource(PRICE_SOURCE_BHAAV_BOOK)
                .bhaavBookId(latestBhaav.getId())
                .isFallback(isFallback)
                .build();
    }

    /**
     * Map entity to DTO.
     */
    private DailyWheatPriceDTO mapToDTO(DailyWheatPrice entity, boolean isFallback) {
        DailyWheatPriceDTO dto = DailyWheatPriceDTO.builder()
                .priceDate(entity.getPriceDate())
                .millId(entity.getMillId())
                .pricePerQuintal(entity.getPricePerQuintal())
                .priceSource(entity.getPriceSource())
                .bhaavBookId(entity.getBhaavBookId())
                .isFallback(isFallback)
                .build();
        dto.setId(entity.getId());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}

