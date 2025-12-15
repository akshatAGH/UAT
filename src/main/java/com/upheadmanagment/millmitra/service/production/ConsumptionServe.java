/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.upheadmanagment.millmitra.dto.request_response.production.ConsumptionDTO;
import com.upheadmanagment.millmitra.dto.request_response.production.record.ConsumptionContain;
import com.upheadmanagment.millmitra.entity.production.ConsumptionData;
import com.upheadmanagment.millmitra.repository.production.ConsumptionDataRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductsRepo;
import com.upheadmanagment.millmitra.service.setting.sales.ProductService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

    /**
     * Retrieves a consumption report for the last four months.
     * This method fetches product data and maps it to consumption details.
     *
     * @return A list of ConsumptionDTO objects containing product and consumption data.
     */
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

    /**
     * Creates a new consumption record for a product.
     * This method saves the consumption data and retrieves the updated consumption report.
     * It also ensures that if no consumption data exists for the last four months,
     * a default entry is created with zero values.
     *
     * @param productId          The ID of the product for which the consumption is being created.
     * @param consumptionContain The consumption details to be saved.
     * @return A ConsumptionDTO object containing the product and updated consumption data.
     */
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