/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.HeaderInformation;
import com.upheadmanagment.millmitra.dto.ShiftReportDTO;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

    
    public ShiftReportDTO getShiftReportTable(LocalDateTime localDateTime) {
        ShiftReportDTO shiftReportDTO = new ShiftReportDTO();

        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());
        productBagMappingRepo.findAllByDeletedFalse().forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + productBagMapping.getBagWeight();
            List<String> subHeaders = millRepo.findAllByDeletedFalse().stream()
                    .map(Mill::getMillName)
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders)
                    .build());
        });
        shiftReportDTO.setHeaderInformation(headerInformation);
        return shiftReportDTO;
    }
}
