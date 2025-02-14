/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.ProductionDetailsDTO;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.ShiftProperties;
import com.upheadmanagment.millmitra.entity.ShiftReport;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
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
    private MillRepo millRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ProductService productService;
    @Autowired
    private MillService millService;

    public ProductionDetailsDTO getProductionDetails() throws AppException {
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        StringBuilder timeFormat = new StringBuilder();
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByToHourAndDeletedFalse(hour).orElseThrow(
                () -> new AppException("Shift properties not found for hour " + hour)
        );
        timeFormat.append(shiftProperties.getFromHour()).append("-").append(shiftProperties.getToHour());
        List<ProductDTO> productDTOList = productsRepo.findAllByDeletedFalse().stream().map(productService::mapFromProductEntity).toList();
        List<MillDTO> millDTOList = millRepo.findAllByDeletedFalse().stream().map(millService::mapFromEntity).toList();
        List<Integer> bagWeightList = productBagMappingRepo.findAllByDeletedFalse().stream().map(ProductBagMapping::getBagWeight).toList();
        ShiftReport shiftReport = shiftReportRepo.findByShiftAndDeletedFalse(shiftProperties.getShift()).orElseThrow(
                () -> new AppException("Shift report not found for shift " + shiftProperties.getShift())
        );

        return ProductionDetailsDTO.builder()
                .shift(shiftProperties.getShift())
                .timeFormat(timeFormat.toString())
                .product(productDTOList)
                .mill(millDTOList)
                .bagWeight(bagWeightList)
                .quantity(shiftReport.getQuantity())
                .remarks(shiftReport.getRemarks())
                .chakki(shiftReport.isChakki())
                .build();

    }


}
