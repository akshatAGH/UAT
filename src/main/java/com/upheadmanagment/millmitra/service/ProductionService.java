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
