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
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedList;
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
    @Autowired
    private ModelMapper modelMapper;

    public ProductionDetailsDTO getProductionDetails() throws AppException {
        LocalDateTime now = LocalDateTime.now();
        LocalTime currentTime = now.toLocalTime();

        ShiftProperties shiftProperties = this.findShiftProperties(currentTime.getHour());

        if (shiftProperties == null) {
            throw new AppException("Shift properties not found for hour");
        }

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

        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse(); // Stage 1
        List<Mill> mills = millRepo.findAllByDeletedFalse(); // Stage 2
        // Base List for rows
        List<TimeFormat> timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime());// Stage 3

        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + "kg";
            List<String> subHeaders = mills.stream()
                    .map(Mill::getMillName)
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders)
                    .build());
        });
        tableDTO.setHeaderInformation(headerInformation);

        // Body Information :
        timeFormats.forEach(timeFrame -> {
            ShiftReportDTO shiftReport = new ShiftReportDTO();
            List<ProductDetailsDTO> productDetails = new ArrayList<>();
            productBagMappings.forEach(productBagMapping -> {
                String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + "kg";
                List<String> reportInformation = new ArrayList<>();
                mills.forEach(mill -> {
                    ShiftReport report = shiftReportRepo.findByProductAndMillAndTimeFormatAndDeletedFalse(productBagMapping, mill, timeFrame).orElse(ShiftReport.builder().build());
                    if (report.getQuantity() != null)
                        reportInformation.add(String.valueOf(report.getQuantity()));
                    else
                        reportInformation.add("--");
                });
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation)
                        .build();
                productDetails.add(productDetailsDTO);
            });
            TimeFormatDTO timeFormatDTO = modelMapper.map(timeFrame, TimeFormatDTO.class);
            shiftReport.setTimeFormat(timeFormatDTO);
            shiftReport.setProductDetails(productDetails);
            bodyInformation.add(shiftReport);
        });

        tableDTO.setBodyInformation(bodyInformation);

        return tableDTO;
    }

    private List<TimeFormat> collectAllToRequestHour(LocalTime requestTime) {
        ShiftProperties shiftProperties = this.findShiftProperties(requestTime.getHour());
        if (shiftProperties == null)
            return List.of();
        List<TimeFormat> response = this.findAllTimeFormatsInShift(shiftProperties);
        List<TimeFormat> removeContent = new ArrayList<>();
        boolean isAfterTime = shiftProperties.getFromHour().getHour() > requestTime.getHour();
        boolean remove = false;
        for (TimeFormat timeFrame : response) {
            if (isAfterTime) {
                if (timeFrame.getFromHour().getHour() >= shiftProperties.getFromHour().getHour())
                    continue;
                if (timeFrame.getFromHour().getHour() >= requestTime.getHour())
                    remove = true;
                if (remove) {
                    removeContent.add(timeFrame);
                }
            } else {
                if (timeFrame.getFromHour().getHour() >= requestTime.getHour())
                    remove = true;
                if (remove) {
                    removeContent.add(timeFrame);
                }
            }

        }
        response.removeAll(removeContent);
        return response;
    }

    private List<TimeFormat> findAllTimeFormatsInShift(ShiftProperties shiftProperties) {
        assert shiftProperties != null;
        if (shiftProperties.getFromHour().getHour() < shiftProperties.getToHour().getHour())
            return timeFormatRepo.findAllByFromHourBetweenOrderByFromHourAsc(shiftProperties.getFromHour(), shiftProperties.getToHour().minusSeconds(1));
        else {
            // OverNight Shift
            List<TimeFormat> beforeMidNight = timeFormatRepo.findAllByFromHourBetweenOrderByFromHourAsc(shiftProperties.getFromHour(), LocalTime.of(23, 59, 59));
            List<TimeFormat> afterMidNight = timeFormatRepo.findAllByFromHourBetweenOrderByFromHourAsc(LocalTime.of(0, 0), shiftProperties.getToHour().minusSeconds(1));
            List<TimeFormat> response = new LinkedList<>();
            response.addAll(beforeMidNight);
            response.addAll(afterMidNight);
            return response;
        }
    }

    private ShiftProperties findShiftProperties(int requestHour) {
        // TODO: Edge cases Day Shift -> 7 - 18 & Night Shift -> 19 - 6
        List<ShiftProperties> shiftProperties = shiftPropertiesRepo.findAllByDeletedFalse();
        for (ShiftProperties shiftProperty : shiftProperties) {
            if (shiftProperty.getFromHour().getHour() == requestHour) {
                return shiftProperty;
            } else if (shiftProperty.getFromHour().getHour() < requestHour && shiftProperty.getToHour().getHour() > requestHour) {
                return shiftProperty;
            }
        }
        if (shiftProperties.size() == 2) {
            return shiftProperties.get(0).getFromHour().getHour() - requestHour > shiftProperties.get(1).getFromHour().getHour() - requestHour ? shiftProperties.get(0) : shiftProperties.get(1);
        } else if (shiftProperties.size() == 1) {
            return shiftProperties.get(0);
        } else {
            return null;
        }
    }
}
