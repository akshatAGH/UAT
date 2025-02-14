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
import com.upheadmanagment.millmitra.repository.*;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
//        LocalDateTime now = ;
        LocalTime currentTime = LocalDateTime.now().toLocalTime().withMinute(0).withSecond(0);

        Optional<ShiftProperties> shiftOpt = shiftPropertiesRepo
                .findByFromHourLessThanEqualAndToHourGreaterThanEqualAndDeletedFalse(LocalTime.of(currentTime.getHour(), 0),
                        LocalTime.of(currentTime.getHour(), 0));

        if (shiftOpt.isEmpty()) {
            shiftOpt = shiftPropertiesRepo.findOvernightShift();
        }

        ShiftProperties shiftProperties = shiftOpt.orElseThrow(() ->
                new AppException("Shift properties not found for hour " + LocalTime.now().getHour())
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
        productionDetailsDTO.setQuantity(null);
        productionDetailsDTO.setRemarks(null);

        return productionDetailsDTO;
    }

    @Transactional
    public ProductionDetailsDTO createProductionDetails(ProductionDetailsDTO productionDetailsDTO) throws AppException {
        // Fetch Product
        Products product = productsRepo.findById(productionDetailsDTO.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found with id " + productionDetailsDTO.getProductId()));

        // Fetch Mill
        Mill mill = millRepo.findById(productionDetailsDTO.getMillId())
                .orElseThrow(() -> new AppException("Mill not found"));

        // Create a new ShiftReport instance
        ShiftReport shiftReport = new ShiftReport();

        // Find or create ProductBagMapping
        Optional<ProductBagMapping> existingMapping = productBagMappingRepo.findByProductAndBagWeight(product, productionDetailsDTO.getBagCount());

        ProductBagMapping productBagMapping = existingMapping.orElseGet(() -> {
            ProductBagMapping newMapping = new ProductBagMapping();
            newMapping.setProduct(product);
            newMapping.setBagWeight(productionDetailsDTO.getBagCount());
            return productBagMappingRepo.save(newMapping);
        });

        // TODO: Parsing error
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh a");
        String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
        String fromHour = array[0];
        String toHour = array[1];

        LocalTime fromTime = LocalTime.parse(fromHour, formatter).withMinute(0).withSecond(0);
        LocalTime toTime = LocalTime.parse(toHour, formatter).withMinute(0).withSecond(0);

        // Fetch Shift Properties
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                .orElseThrow(() -> new AppException("Shift properties not found for shift " + productionDetailsDTO.getShift()));

        // Fetch TimeFormat using converted times
        TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                .orElseThrow(() -> new AppException("Time format not found for " + productionDetailsDTO.getTimeFormat()));

        // Populate ShiftReport
        shiftReport.setShiftProperties(shiftProperties);
        shiftReport.setTimeFormat(timeFormat);
        shiftReport.setProduct(productBagMapping);
        shiftReport.setMill(mill);
        shiftReport.setQuantity(productionDetailsDTO.getQuantity());
        shiftReport.setRemarks(productionDetailsDTO.getRemarks());
        shiftReport.setChakki(productionDetailsDTO.isChakki());

        // Save ShiftReport
        shiftReportRepo.save(shiftReport);

        // Update and return ProductionDetailsDTO
        productionDetailsDTO.setShift(shiftReport.getShiftProperties().getShift());
        productionDetailsDTO.setTimeFormat(timeFormat.getFromHour() + " - " + timeFormat.getToHour());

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
                .fromHour(LocalTime.of(7, 0))
                .toHour(LocalTime.of(8, 0))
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

            List<String> reportInformation = new ArrayList<>();
            subHeaders.forEach(e -> {
                if (e.equalsIgnoreCase("vikrant")) {
                    reportInformation.add("--");
                } else {
                    reportInformation.add(String.valueOf(BigDecimal.valueOf(20)));
                }
            });
            ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                    .products(productName)
                    .totalWeight(reportInformation)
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
