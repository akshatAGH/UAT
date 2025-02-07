/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.records.ConsumptionContain;
import com.upheadmanagment.millmitra.dto.records.ConsumptionDTO;
import com.upheadmanagment.millmitra.entity.ConsumptionData;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.repository.ConsumptionDataRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class ConsumptionServe {
    @Autowired
    private ConsumptionDataRepo consumptionDataRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private ProductService productService;

    public List<ConsumptionDTO> getConsumptionReport() {
        LocalDate fourMonthsAgo = LocalDate.now().minusMonths(4);
        return productsRepo.findAllByDeletedFalse().stream().map(
                products -> {
                    List<ConsumptionContain> consumptionData = consumptionDataRepo.findAllByProductIdAndMonthDateAfterOrderByMonthDateAsc(products.getId(), fourMonthsAgo).stream().map(
                            consumptionDataEntity -> new ConsumptionContain(
                                    consumptionDataEntity.getMonthDate(),
                                    consumptionDataEntity.getOpening(),
                                    consumptionDataEntity.getReceived(),
                                    consumptionDataEntity.getUsed(),
                                    consumptionDataEntity.getPalti(),
                                    consumptionDataEntity.getClosing())
                    ).toList();

                    if (consumptionData.isEmpty()) {
                        consumptionData = List.of(
                                new ConsumptionContain(
                                        LocalDate.now().withDayOfMonth(1),
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO,
                                        BigDecimal.ZERO
                                )
                        );
                    }

                    return ConsumptionDTO.builder()
                            .product(productService.mapFromProductEntity(products))
                            .consumptionContains(consumptionData)
                            .build();
                }
        ).toList();
    }

    @Transactional
    public ConsumptionDTO createConsumption(Long productId, ConsumptionContain consumptionContain) {
        LocalDate fourMonthsAgo = LocalDate.now().minusMonths(4);
        ConsumptionData consumptionData = ConsumptionData.builder()
                .monthDate(LocalDate.now().withDayOfMonth(1))
                .opening(consumptionContain.opening())
                .received(consumptionContain.received())
                .used(consumptionContain.used())
                .palti(consumptionContain.palti())
                .closing(consumptionContain.closing())
                .productId(productId).build();

        consumptionDataRepo.save(consumptionData);
        List<ConsumptionContain> consumptionContainList = consumptionDataRepo.findAllByProductIdAndMonthDateAfterOrderByMonthDateAsc(productId, fourMonthsAgo).stream().map(
                consumptionDataEntity -> new ConsumptionContain(
                        consumptionDataEntity.getMonthDate(),
                        consumptionDataEntity.getOpening(),
                        consumptionDataEntity.getReceived(),
                        consumptionDataEntity.getUsed(),
                        consumptionDataEntity.getPalti(),
                        consumptionDataEntity.getClosing())
        ).toList();

        if (consumptionContainList.isEmpty()) {
            consumptionContainList = List.of(
                    new ConsumptionContain(
                            LocalDate.now().withDayOfMonth(1),
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO
                    )
            );
        }

        return ConsumptionDTO.builder()
                .product(productService.mapFromProductEntity(productsRepo.findById(productId).orElse(null)))
                .consumptionContains(consumptionContainList)
                .build();
    }
}