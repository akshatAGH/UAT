/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.swing.text.DateFormatter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
        LocalTime currentTime = now.toLocalTime();

        Optional<ShiftProperties> shiftOpt = shiftPropertiesRepo
                .findByFromHourLessThanEqualAndToHourGreaterThanEqualAndDeletedFalse(currentTime, currentTime);

        if (shiftOpt.isEmpty()) {
            shiftOpt = shiftPropertiesRepo.findOvernightShift();
        }

        ShiftProperties shiftProperties = shiftOpt.orElseThrow(() ->
                new AppException("Shift properties not found for hour " + currentTime)
        );

        Shift shift = shiftProperties.getShift();

        TimeFormat timeFormat = timeFormatRepo.findFirstByToHourBeforeOrderByToHourDesc(currentTime)
                .orElseThrow(() -> new AppException("Previous shift properties not found for hour " + currentTime));

        List<ProductDTO> productDTOList = productsRepo.findAllByDeletedFalse().stream()
                .map(productService::mapFromProductEntity).toList();
        List<MillDTO> millDTOList = millRepo.findAllByDeletedFalse().stream()
                .map(millService::mapFromEntity).toList();
        List<Integer> bagWeightList = productBagMappingRepo.findAllByDeletedFalse().stream()
                .map(ProductBagMapping::getBagWeight).toList();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh a");
        String formattedFromHour = timeFormat.getFromHour().format(formatter);
        String formattedToHour = timeFormat.getToHour().format(formatter);

        ProductionDetailsDTO productionDetailsDTO = new ProductionDetailsDTO();
        productionDetailsDTO.setId(1L);
        productionDetailsDTO.setCreatedAt(LocalDateTime.now());
        productionDetailsDTO.setUpdatedAt(LocalDateTime.now());
        productionDetailsDTO.setCreatedBy(1L);
        productionDetailsDTO.setUpdatedBy(1L);
        productionDetailsDTO.setProduct(productDTOList);
        productionDetailsDTO.setMill(millDTOList);
        productionDetailsDTO.setBagWeight(bagWeightList);
        productionDetailsDTO.setTimeFormat(formattedFromHour + " - " + formattedToHour);
        productionDetailsDTO.setShift(shift);
        productionDetailsDTO.setQuantity(BigDecimal.valueOf(20));
        productionDetailsDTO.setRemarks("Remarks");
        productionDetailsDTO.setChakki(false);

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

        shiftReport.setShiftProperties(null);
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
