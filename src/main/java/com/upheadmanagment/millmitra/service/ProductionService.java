/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductionService {

    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private TimeFormatRepo timeFormatRepo;
    @Autowired
    private ShiftReportRepo shiftReportRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private MillRepo millRepo;


    public ProductionTableDTO getShiftReportTable(LocalDateTime localDateTime) {

        int hour = localDateTime.getHour();
        boolean isAM = hour < 12;
        hour = isAM ? hour : hour - 12;

//        ShiftProperties shiftProperties = shiftPropertiesRepo.findByBetweenFro(hour, isAM);

        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse(); // Stage 1
        List<Mill> mills = millRepo.findAllByDeletedFalse(); // Stage 2
        // Base List for rows
//        List<TimeFormat> timeFormats = timeFormatRepo.findTimeFormatsWithinRange(); // Stage 3

        // TableInformation
        ProductionTableDTO tableDTO = new ProductionTableDTO();
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();
        ShiftReportDTO shiftReport = new ShiftReportDTO();
        List<ProductDetailsDTO> productDetails = new ArrayList<>();
        TimeFormatDTO timeFormatDTO = TimeFormatDTO.builder()
//                .fromHour(7)
//                .toHour(8)
//                .fromHourMeridiem("AM")
//                .toHourMeridiem("AM")
                .build();
        timeFormatDTO.setId(1L);
        timeFormatDTO.setCreatedAt(LocalDateTime.now());
        timeFormatDTO.setUpdatedAt(LocalDateTime.now());
        timeFormatDTO.setCreatedBy(1L);
        timeFormatDTO.setUpdatedBy(1L);
        shiftReport.setTimeFormat(timeFormatDTO);

        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + "kg";
            List<String> subHeaders = mills.stream()
                    .map(Mill::getMillName)
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders)
                    .build());

            List<BigDecimal> reportInformarion = new ArrayList<>();
            subHeaders.forEach(e -> reportInformarion.add(BigDecimal.valueOf(20)));
            ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                    .products(productName)
                    .totalWeight(reportInformarion)
                    .build();
            productDetails.add(productDetailsDTO);
        });
        shiftReport.setProductDetails(productDetails);
        bodyInformation.add(shiftReport);

        tableDTO.setHeaderInformation(headerInformation);
        tableDTO.setBodyInformation(bodyInformation);

        return tableDTO;
    }
}
