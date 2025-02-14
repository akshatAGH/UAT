/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.ShiftProperties;
import com.upheadmanagment.millmitra.entity.ShiftReport;
import com.upheadmanagment.millmitra.enums.Meridiem;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
    @Autowired
    private ModelMapper modelMapper;

    public ProductionDetailsDTO getProductionDetails() throws AppException {
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        String currentMeridian = now.getHour() >= 12 ? "PM" : "AM";
        StringBuilder timeFormat = new StringBuilder();
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByToHourAndToHourMeridiemAndDeletedFalse(
                hour, Meridiem.valueOf(currentMeridian)
        ).orElseThrow(
                () -> new AppException("Shift properties not found for hour " + hour + " " + currentMeridian)
        );
        timeFormat.append(shiftProperties.getFromHour()).append(shiftProperties.getFormHourMeridiem()).append("-").append(shiftProperties.getToHour()).append(shiftProperties.getToHourMeridiem());
        List<ProductDTO> productDTOList = productsRepo.findAllByDeletedFalse().stream().map(productService::mapFromProductEntity).toList();
        List<MillDTO> millDTOList = millRepo.findAllByDeletedFalse().stream().map(millService::mapFromEntity).toList();
        List<Integer> bagWeightList = productBagMappingRepo.findAllByDeletedFalse().stream().map(ProductBagMapping::getBagWeight).toList();

        ProductionDetailsDTO productionDetailsDTO = modelMapper.map(shiftProperties, ProductionDetailsDTO.class);

        productionDetailsDTO.setProduct(productDTOList);
        productionDetailsDTO.setMill(millDTOList);
        productionDetailsDTO.setBagWeight(bagWeightList);
        productionDetailsDTO.setTimeFormat(timeFormat.toString());
        return productionDetailsDTO;
    }

    public ProductionDetailsDTO createProductionDetails(ProductionDetailsDTO productionDetailsDTO) throws AppException {
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        String currentMeridian = now.getHour() >= 12 ? "PM" : "AM";
        ShiftReport shiftReport = new ShiftReport();
        String[] times = productionDetailsDTO.getTimeFormat().split("-");
        String fromHour = times[0].substring(0, times[0].length() - 2);
        String toHour = times[1].substring(0, times[1].length() - 2);
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByFromHourAndToHourAndDeletedFalse(Integer.parseInt(fromHour), Integer.parseInt(toHour)).orElseThrow(
                () -> new AppException("Shift properties not found for hour " + hour + " " + currentMeridian)
        );
        shiftReport.setShiftProperties(shiftProperties);
        shiftReport.setQuantity(productionDetailsDTO.getQuantity());
        shiftReport.setRemarks(productionDetailsDTO.getRemarks());
        shiftReport.setChakki(productionDetailsDTO.isChakki());
        shiftReport.setDeleted(false);
        shiftReportRepo.save(shiftReport);
        return productionDetailsDTO;

    }

    public ProductionTableDTO getShiftReportTable(LocalDateTime localDateTime) {

        int hour = localDateTime.getHour();
        boolean isAM = hour < 12;
        hour = isAM ? hour : hour - 12;

//        ShiftProperties shiftProperties = shiftPropertiesRepo.findByBetweenFro(hour, isAM);

        ProductionTableDTO tableDTO = new ProductionTableDTO();

        List<HeaderInformation> headerInformation = new ArrayList<>();
        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());

        ShiftReportDTO shiftReport = new ShiftReportDTO();
        List<ProductDetailsDTO> productDetails = new ArrayList<>();
        TimeFormatDTO timeFormatDTO = TimeFormatDTO.builder()
                .fromHour(7)
                .toHour(8)
                .fromHourMeridiem("AM")
                .toHourMeridiem("AM")
                .build();
        timeFormatDTO.setId(1L);
        timeFormatDTO.setCreatedAt(LocalDateTime.now());
        timeFormatDTO.setUpdatedAt(LocalDateTime.now());
        timeFormatDTO.setCreatedBy(1L);
        timeFormatDTO.setUpdatedBy(1L);
        shiftReport.setTimeFormat(timeFormatDTO);

        productBagMappingRepo.findAllByDeletedFalse().forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + "kg";
            List<String> subHeaders = millRepo.findAllByDeletedFalse().stream()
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
