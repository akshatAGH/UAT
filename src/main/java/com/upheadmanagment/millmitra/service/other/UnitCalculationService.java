/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.other;

import com.upheadmanagment.millmitra.dto.request_response.other.UnitCalculationDTO;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Performs bag ↔ quintal quantity and price conversions for a given {@code ProductBagMapping}.
 *
 * <p>Used by the UI to pre-fill / validate fields before submitting forms.
 */
@Service
@RequiredArgsConstructor
public class UnitCalculationService {

    private final ProductBagMappingRepo productBagMappingRepo;
    private final SalesSaudaHelper salesSaudaHelper;

    /**
     * Accepts a {@link UnitCalculationDTO} with at least one quantity or price field
     * and returns a fully-populated DTO where every missing value has been computed
     * using {@link SalesSaudaHelper}.
     *
     * <p>Conversion rules:
     * <ul>
     *   <li>If only bags supplied  → quintal = getQuintalValueFromBag(bags, bw, npu)</li>
     *   <li>If only quintal supplied → bags = getBagValueFromQuintal(quintal, bw, npu)</li>
     *   <li>If only pricePerBag supplied → pricePerQuintal = getPricePerQuintal(bagPrice, bw, npu)</li>
     *   <li>If only pricePerQuintal supplied → pricePerBag = getPricePerBag(quintalPrice, bw, npu)</li>
     *   <li>If both sides supplied, both are kept as-is.</li>
     * </ul>
     *
     * @param dto request DTO
     * @return fully-populated response DTO
     * @throws InvalidArgumentException when {@code productBagMappingId} is null
     * @throws EntityNotFoundException  when the mapping is not found
     */
    public UnitCalculationDTO calculate(UnitCalculationDTO dto)
            throws InvalidArgumentException, EntityNotFoundException {

        if (dto.getProductBagMappingId() == null) {
            throw new InvalidArgumentException("productBagMappingId is required");
        }

        ProductBagMapping pbm = productBagMappingRepo
                .findByIdAndDeletedFalse(dto.getProductBagMappingId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "ProductBagMapping not found for id: " + dto.getProductBagMappingId()));

        BigDecimal bw  = (pbm.getBagWeight()  != null && pbm.getBagWeight()  > 0)
                ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm.getNoPerUnit() != null && pbm.getNoPerUnit().compareTo(BigDecimal.ZERO) > 0)
                ? pbm.getNoPerUnit() : BigDecimal.ONE;

        // ── Quantity calculation ──────────────────────────────────────────────
        BigDecimal bags    = dto.getQuantityInBags();
        BigDecimal quintal = dto.getQuantityInQuintal();

        if (bags != null && quintal == null) {
            quintal = salesSaudaHelper.getQuintalValueFromBag(bags, bw, npu);
        } else if (quintal != null && bags == null) {
            bags = salesSaudaHelper.getBagValueFromQuintal(quintal, bw, npu);
        }

        // ── Price calculation ─────────────────────────────────────────────────
        BigDecimal priceBag    = dto.getPricePerBag();
        BigDecimal priceQuintal = dto.getPricePerQuintal();

        if (priceBag != null && priceQuintal == null) {
            priceQuintal = salesSaudaHelper.getPricePerQuintal(priceBag, bw, npu);
        } else if (priceQuintal != null && priceBag == null) {
            priceBag = salesSaudaHelper.getPricePerBag(priceQuintal, bw, npu);
        }

        return UnitCalculationDTO.builder()
                .productBagMappingId(dto.getProductBagMappingId())
                .quantityInBags(bags)
                .quantityInQuintal(quintal)
                .pricePerBag(priceBag)
                .pricePerQuintal(priceQuintal)
                .bagWeight(bw)
                .noPerUnit(npu)
                .build();
    }
}

