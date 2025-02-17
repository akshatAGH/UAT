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
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
public class ProductionService {

    private final String displayFormat = "hh:mm a";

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
    @Autowired
    private TotalShiftReportRepo totalShiftReportRepo;

    public ProductionDetailsDTO getProductionDetails() throws AppException {
//        LocalDateTime now = ;
        LocalTime currentTime = LocalDateTime.now().toLocalTime().withMinute(0).withSecond(0);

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

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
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
        productionDetailsDTO.setRemarks(null);

        if (shiftProperties.isStatingShift() && shiftProperties.getFromHour().equals(timeFormat.getFromHour())) {
            productionDetailsDTO.setShiftId(generateShiftId());
        } else {
            TotalShiftReport totalShiftReport = totalShiftReportRepo.findDistinctFirstByOrderByCreatedAtDesc().orElse(null);
            if (totalShiftReport == null) {
                productionDetailsDTO.setShiftId(generateShiftId());
            } else {
                productionDetailsDTO.setShiftId(totalShiftReport.getShiftId());
            }
        }

        return productionDetailsDTO;
    }

    @Transactional
    public ProductionDetailsDTO createProductionDetails(ProductionDetailsDTO productionDetailsDTO) throws AppException {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
        String fromHour = array[0].trim();
        String toHour = array[1].trim();

        LocalTime fromTime = LocalTime.parse(fromHour, formatter).withMinute(0).withSecond(0);
        LocalTime toTime = LocalTime.parse(toHour, formatter).withMinute(0).withSecond(0);

        // Fetch Shift Properties
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                .orElseThrow(() -> new AppException("Shift properties not found for shift " + productionDetailsDTO.getShift()));

        // Fetch TimeFormat using converted times
        TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                .orElseThrow(() -> new AppException("Time format not found for " + productionDetailsDTO.getTimeFormat()));

        if (productionDetailsDTO.isDownTime()) {
            ShiftReport shiftReport = new ShiftReport();
            shiftReport.setShiftProperties(shiftProperties);
            shiftReport.setTimeFormat(timeFormat);
            shiftReport.setRemarks(productionDetailsDTO.getRemarks());
            shiftReportRepo.save(shiftReport);
            return productionDetailsDTO;
        }
        for (CollectProductionProduct collectProductionProduct : productionDetailsDTO.getProductionDetails()) {
            // Fetch Product
            Products product = productsRepo.findById(collectProductionProduct.productId())
                    .orElse(null);

            // Fetch Mill
            Mill mill = millRepo.findById(collectProductionProduct.millId())
                    .orElse(null);

            if (product == null || mill == null) {
                log.error("Product or Mill not found for id: {}, {}", collectProductionProduct.productId(), collectProductionProduct.millId());
                continue;
            }

            // Find or create ProductBagMapping
            Optional<ProductBagMapping> existingMapping = productBagMappingRepo.findByProductAndBagWeight(product, collectProductionProduct.bagWeight());

            ProductBagMapping productBagMapping = existingMapping.orElseGet(() -> {
                ProductBagMapping newMapping = new ProductBagMapping();
                newMapping.setProduct(product);
                newMapping.setBagWeight(collectProductionProduct.bagWeight());
                return productBagMappingRepo.save(newMapping);
            });

            ShiftReport shiftReport = shiftReportRepo.findByProductAndMillAndTimeFormatAndShiftIdAndDeletedFalse(
                    productBagMapping,
                    mill,
                    timeFormat,
                    productionDetailsDTO.getShiftId()
            ).orElse(ShiftReport.builder().shiftId(productionDetailsDTO.getShiftId()).build());
            shiftReport.setShiftProperties(shiftProperties);
            shiftReport.setTimeFormat(timeFormat);
            shiftReport.setRemarks(productionDetailsDTO.getRemarks());

            // Populate ShiftReport
            shiftReport.setProduct(productBagMapping);
            shiftReport.setMill(mill);
            shiftReport.setQuantity(collectProductionProduct.quantity());
            shiftReport.setChakki(collectProductionProduct.chakki());

            // Save ShiftReport
            shiftReportRepo.save(shiftReport);

            totalShiftInformationUpdate(productionDetailsDTO.getShiftId(), productBagMapping, mill, collectProductionProduct.chakki(), collectProductionProduct.quantity());
        }
        return productionDetailsDTO;
    }

    public ProductionTableDTO getShiftReportTable(LocalDateTime localDateTime) {

        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse(); // Stage 1
        List<Mill> mills = millRepo.findAllByDeletedFalse(); // Stage 2
        // Base List for rows
        List<TimeFormat> timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime());// Stage 3

        AtomicReference<String> shiftId = new AtomicReference<>();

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
                    if (report.getQuantity() != null) {
                        shiftId.set(report.getShiftId());
                        reportInformation.add(String.valueOf(report.getQuantity()));
                    } else
                        reportInformation.add("--");
                });
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation)
                        .build();
                productDetails.add(productDetailsDTO);
            });
            TimeFormatDTO timeFormatDTO = modelMapper.map(timeFrame, TimeFormatDTO.class);
            shiftReport.setFirstColumnInfo(timeFormatDTO.getFromHour() + " - " + timeFormatDTO.getToHour());
            shiftReport.setTimeFormat(timeFormatDTO);
            shiftReport.setProductDetails(productDetails);
            bodyInformation.add(shiftReport);
        });

        // Footer Information :
        List<FooterInformation> footerInformation = new ArrayList<>();
        footerInformation.add(
                FooterInformation.builder()
                        .footerName("Total")
                        .totalAmounts(List.of())
                        .build());
        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + "kg";
            List<BigDecimal> total = new ArrayList<>();
            mills.forEach(mill -> {
                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftIdAndProductAndMillAndDeletedFalse(shiftId.get(), productBagMapping, mill)
                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                total.add(totalShiftReport.getQuantity());
            });
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total)
                    .build();
            footerInformation.add(productDetailsDTO);
        });
        tableDTO.setFooterInformation(footerInformation);
        tableDTO.setBodyInformation(bodyInformation);

        return tableDTO;
    }

    public List<HeaderInformation> getAdjustmentFieldInformation() {
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();
        List<Mill> mills = millRepo.findAllByDeletedFalse();
        List<HeaderInformation> headerInformation = new ArrayList<>();
        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + "kg";
            List<String> subHeaders = mills.stream()
                    .map(Mill::getMillName)
                    .toList();
            List<MillDTO> subHeaderIds = mills.stream()
                    .map(millService::mapFromEntity)
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .headerId(productBagMapping.getId())
                    .subHeaders(subHeaders)
                    .millList(subHeaderIds)
                    .build());
        });

        return headerInformation;
    }

    @Transactional
    protected void totalShiftInformationUpdate(String shiftId, ProductBagMapping productBagMapping, Mill mill, boolean chakki, BigDecimal quantity) {
        TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftIdAndProductAndMillAndDeletedFalse(shiftId, productBagMapping, mill).orElse(
                TotalShiftReport.builder()
                        .product(productBagMapping)
                        .mill(mill)
                        .quantity(BigDecimal.ZERO)
                        .shiftId(shiftId)
                        .chakki(chakki)
                        .build()
        );

        totalShiftReport.setQuantity(totalShiftReport.getQuantity().add(quantity));
        totalShiftReportRepo.save(totalShiftReport);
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

    private String generateShiftId() {
        return UUID.randomUUID().toString();
    }
}
