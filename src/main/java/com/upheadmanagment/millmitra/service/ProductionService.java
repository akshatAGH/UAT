/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.dto.records.AdjustmentReport;
import com.upheadmanagment.millmitra.dto.records.CollectProductionProduct;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProductionService {

    private final String displayFormat = "hh:mm a";
    private final String bagWeight = "kg";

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
    @Autowired
    private AdjustmentRepo adjustmentRepo;
    @Autowired
    private SmallPackingRepo smallPackingRepo;
    @Autowired
    private TotalSmallPackingRepo totalSmallPackingRepo;
    @Autowired
    private SmallPackingService smallPackingService;
    @Autowired
    private ShootingService shootingService;
    @Autowired
    private ShootingRepo shootingRepo;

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

        List<ProductDTO> productDTOList = productsRepo.findAllByInternalBrandFalseAndDeletedFalse().stream()
                .map(productService::mapFromProductEntity).toList();
        List<MillDTO> millDTOList = millRepo.findAllByDeletedFalse().stream()
                .map(millService::mapFromEntity).toList();
        Set<Integer> bagWeightList = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse().stream()
                .map(ProductBagMapping::getBagWeight).map(Double::intValue).collect(Collectors.toCollection(TreeSet::new));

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

        LocalTime fromTime = LocalTime.parse(fromHour, formatter).withSecond(0);
        LocalTime toTime = LocalTime.parse(toHour, formatter).withSecond(0);

        // Fetch Shift Properties
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                .orElseThrow(() -> new AppException("Shift properties not found for shift " + productionDetailsDTO.getShift()));

        // Fetch TimeFormat using converted times
        TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                .orElseThrow(() -> new AppException("Time format not found for " + productionDetailsDTO.getTimeFormat()));

        if (productionDetailsDTO.isDownTime()) {
            ShiftReport shiftReport = new ShiftReport();
            shiftReport.setShiftId(productionDetailsDTO.getShiftId());
            shiftReport.setShiftProperties(shiftProperties);
            shiftReport.setTimeFormat(timeFormat);
            shiftReport.setRemarks(productionDetailsDTO.getRemarks());
            shiftReportRepo.save(shiftReport);
            return productionDetailsDTO;
        }
        for (CollectProductionProduct collectProductionProduct : productionDetailsDTO.getProductionDetails()) {
            Products product = productsRepo.findById(collectProductionProduct.productId())
                    .orElse(null);

            Mill mill = millRepo.findById(collectProductionProduct.millId())
                    .orElse(null);

            if (product == null || mill == null) {
                log.error("Product or Mill not found for id: {}, {}", collectProductionProduct.productId(), collectProductionProduct.millId());
                continue;
            }

            // Find or create ProductBagMapping
            Optional<ProductBagMapping> existingMapping = productBagMappingRepo.findByProductAndBagWeightAndInternalBrandFalseAndDeletedFalse(product, collectProductionProduct.bagWeight());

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

            totalShiftInformationUpdate(productionDetailsDTO.getShiftId(), productBagMapping, mill, collectProductionProduct.chakki(), collectProductionProduct.quantity(), shiftProperties.getShift());
        }
        return productionDetailsDTO;
    }

    // TODO: Total shift display wrong information
    public ProductionTableDTO getShiftReportTable(LocalDateTime localDateTime, Shift shift) throws InvalidArgumentException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
        List<Mill> mills = millRepo.findAllByDeletedFalse(); // Stage 2 find all mills

        /**
         *  1. check is request past information or not
         **/

        ShiftProperties shiftProperties;
        List<TimeFormat> timeFormats;
        if (isPastInformation(localDateTime)) {
            localDateTime = collectToDate(localDateTime, shift);
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else {
            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
            timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
        }

        if (shiftProperties == null) {
            throw new InvalidArgumentException("Shift properties not found for hour " + localDateTime.toLocalTime().getHour());
        }

        LocalDateTime fromDate = getFromDate(localDateTime, shiftProperties); // Stage 4 find from date
//        TotalShiftReport totalShiftReports = totalShiftReportRepo.findDistinctFirstByOrderByCreatedAtDesc().orElse(TotalShiftReport.builder().shiftId(generateShiftId()).build());
        TotalShiftReport totalShiftReports = totalShiftReportRepo.findTopByShiftAndCreatedAtBetweenOrderByCreatedAtDesc(shiftProperties.getShift(), fromDate, localDateTime).orElse(TotalShiftReport.builder().shiftId(generateShiftId()).build());

        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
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
                String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
                List<String> reportInformation = new ArrayList<>();
                mills.forEach(mill -> {
                    ShiftReport report = shiftReportRepo.findByProductAndMillAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, mill, timeFrame, totalShiftReports.getShiftId()).orElse(ShiftReport.builder().build());
                    if (report.getQuantity() != null) {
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

            shiftReport.setFirstColumnInfo(timeFrame.getFromHour().format(formatter) + " - " + timeFrame.getToHour().format(formatter));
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
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
            List<BigDecimal> total = new ArrayList<>();
            mills.forEach(mill -> {
                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndMillAndDeletedFalse(shiftProperties.getShift(), totalShiftReports.getShiftId(), productBagMapping, mill)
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

        List<Adjustment> adjustmentList = adjustmentRepo.findAllByCreatedAtBetween(localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));

        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(totalShiftReports.getShiftId()).stream().map(TotalSmallPacking::getId).collect(Collectors.toList());
        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
        tableDTO.setSmallPacking(smallPackings);

        shootingRepo.findByShiftIdAndDeletedFalse(totalShiftReports.getShiftId()).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting, mills)));

        tableDTO.setShiftId(totalShiftReports.getShiftId());
        return tableDTO;
    }

    public ProductionTableDTO getShiftReportTableInPercentage(LocalDateTime localDateTime, Shift shift) throws InvalidArgumentException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
        List<Mill> mills = millRepo.findAllByDeletedFalse(); // Stage 2 find all mills

        /**
         *  1. check is request past information or not
         **/

        ShiftProperties shiftProperties;
        List<TimeFormat> timeFormats;
        if (isPastInformation(localDateTime)) {
            localDateTime = collectToDate(localDateTime, shift);
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else {
            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
            timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
        }

        if (shiftProperties == null) {
            throw new InvalidArgumentException("Shift properties not found for hour " + localDateTime.toLocalTime().getHour());
        }

        LocalDateTime fromDate = getFromDate(localDateTime, shiftProperties); // Stage 4 find from date
//        TotalShiftReport totalShiftReports = totalShiftReportRepo.findDistinctFirstByOrderByCreatedAtDesc().orElse(TotalShiftReport.builder().shiftId(generateShiftId()).build());
        TotalShiftReport totalShiftReports = totalShiftReportRepo.findTopByShiftAndCreatedAtBetweenOrderByCreatedAtDesc(shiftProperties.getShift(), fromDate, localDateTime).orElse(TotalShiftReport.builder().shiftId(generateShiftId()).build());

        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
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
                String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
                List<String> reportInformation = new ArrayList<>();
                mills.forEach(mill -> {
                    ShiftReport report = shiftReportRepo.findByProductAndMillAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, mill, timeFrame, totalShiftReports.getShiftId()).orElse(ShiftReport.builder().build());
                    TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndMillAndDeletedFalse(shiftProperties.getShift(), totalShiftReports.getShiftId(), productBagMapping, mill)
                            .orElse(TotalShiftReport.builder().quantity(BigDecimal.ONE).build());
                    if (report.getQuantity() != null) {
                        reportInformation.add(String.valueOf(report.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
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

            shiftReport.setFirstColumnInfo(timeFrame.getFromHour().format(formatter) + " - " + timeFrame.getToHour().format(formatter));
            shiftReport.setTimeFormat(timeFormatDTO);
            shiftReport.setProductDetails(productDetails);
            bodyInformation.add(shiftReport);
        });

        BigDecimal sumOfAllTotal = totalShiftReportRepo.findAllByShiftIdAndShiftAndDeletedFalse(totalShiftReports.getShiftId(), shiftProperties.getShift()).stream()
                .map(TotalShiftReport::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sumOfAllTotal.compareTo(BigDecimal.ZERO) == 0) {
            sumOfAllTotal = BigDecimal.ONE;
        }

        // Footer Information :
        List<FooterInformation> footerInformation = new ArrayList<>();
        footerInformation.add(
                FooterInformation.builder()
                        .footerName("Total")
                        .totalAmounts(List.of())
                        .build());
        BigDecimal finalSumOfAllTotal = sumOfAllTotal;
        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
            List<BigDecimal> total = new ArrayList<>();
            mills.forEach(mill -> {
                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndMillAndDeletedFalse(shiftProperties.getShift(), totalShiftReports.getShiftId(), productBagMapping, mill)
                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                total.add(totalShiftReport.getQuantity().divide(finalSumOfAllTotal, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
            });
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total)
                    .build();
            footerInformation.add(productDetailsDTO);
        });
        tableDTO.setFooterInformation(footerInformation);

        tableDTO.setBodyInformation(bodyInformation);

        List<Adjustment> adjustmentList = adjustmentRepo.findAllByCreatedAtBetween(localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));

        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(totalShiftReports.getShiftId()).stream().map(TotalSmallPacking::getId).collect(Collectors.toList());
        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
        tableDTO.setSmallPacking(smallPackings);

        shootingRepo.findByShiftIdAndDeletedFalse(totalShiftReports.getShiftId()).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting, mills)));

        tableDTO.setShiftId(totalShiftReports.getShiftId());
        return tableDTO;
    }

    public ProductionTableDTO getShiftReportTableInKG(LocalDateTime localDateTime, Shift shift) throws InvalidArgumentException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
        List<Mill> mills = millRepo.findAllByDeletedFalse(); // Stage 2 find all mills

        /**
         *  1. check is request past information or not
         **/

        ShiftProperties shiftProperties;
        List<TimeFormat> timeFormats;
        if (isPastInformation(localDateTime)) {
            localDateTime = collectToDate(localDateTime, shift);
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else {
            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
            timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
        }

        if (shiftProperties == null) {
            throw new InvalidArgumentException("Shift properties not found for hour " + localDateTime.toLocalTime().getHour());
        }

        LocalDateTime fromDate = getFromDate(localDateTime, shiftProperties); // Stage 4 find from date
//        TotalShiftReport totalShiftReports = totalShiftReportRepo.findDistinctFirstByOrderByCreatedAtDesc().orElse(TotalShiftReport.builder().shiftId(generateShiftId()).build());
        TotalShiftReport totalShiftReports = totalShiftReportRepo.findTopByShiftAndCreatedAtBetweenOrderByCreatedAtDesc(shiftProperties.getShift(), fromDate, localDateTime).orElse(TotalShiftReport.builder().shiftId(generateShiftId()).build());

        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName("Hour")
                .subHeaders(List.of())
                .build());

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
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
                String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
                List<String> reportInformation = new ArrayList<>();
                mills.forEach(mill -> {
                    ShiftReport report = shiftReportRepo.findByProductAndMillAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, mill, timeFrame, totalShiftReports.getShiftId()).orElse(ShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        reportInformation.add(String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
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

            shiftReport.setFirstColumnInfo(timeFrame.getFromHour().format(formatter) + " - " + timeFrame.getToHour().format(formatter));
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
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
            List<BigDecimal> total = new ArrayList<>();
            mills.forEach(mill -> {
                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndMillAndDeletedFalse(shiftProperties.getShift(), totalShiftReports.getShiftId(), productBagMapping, mill)
                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                total.add(totalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
            });
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total)
                    .build();
            footerInformation.add(productDetailsDTO);
        });
        tableDTO.setFooterInformation(footerInformation);

        tableDTO.setBodyInformation(bodyInformation);

        List<Adjustment> adjustmentList = adjustmentRepo.findAllByCreatedAtBetween(localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));

        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(totalShiftReports.getShiftId()).stream().map(TotalSmallPacking::getId).collect(Collectors.toList());
        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
        tableDTO.setSmallPacking(smallPackings);

        shootingRepo.findByShiftIdAndDeletedFalse(totalShiftReports.getShiftId()).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting, mills)));

        tableDTO.setShiftId(totalShiftReports.getShiftId());
        return tableDTO;
    }

    public List<HeaderInformation> getAdjustmentFieldInformation() {
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse();
        List<Mill> mills = millRepo.findAllByDeletedFalse();
        List<HeaderInformation> headerInformation = new ArrayList<>();
        productBagMappings.forEach(productBagMapping -> {
            String productName = productBagMapping.getProduct().getProductName() + " " + productBagMapping.getBagWeight() + bagWeight;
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
    public List<AdjustmentReport> createAdjustmentReport(AdjustmentRequestDTO requestDTO) throws AppException {
        List<AdjustmentDTO> adjustmentDTOList = requestDTO.getProductionDetails();
        List<Adjustment> adjustments = new ArrayList<>();

        for (AdjustmentDTO adjustment : adjustmentDTOList) {
            ProductBagMapping productBagMapping = productBagMappingRepo.findById(adjustment.getProductId())
                    .orElseThrow(() -> new AppException("Product Bag Mapping not found for id " + adjustment.getProductId()));
            Mill mill = millRepo.findById(adjustment.getMillId())
                    .orElseThrow(() -> new AppException("Mill not found for id " + adjustment.getMillId()));

            Adjustment adjustmentEntity = new Adjustment();
            adjustmentEntity.setProduct(productBagMapping);
            adjustmentEntity.setMill(mill);
            adjustmentEntity.setQuantity(adjustment.getQuantity());
            adjustmentEntity.setShiftId(requestDTO.getShiftId());
            adjustments.add(adjustmentEntity);
        }

        adjustmentRepo.saveAll(adjustments);

        return this.mapFromAdjustmentReport(adjustments);
    }

    @Transactional
    protected void totalShiftInformationUpdate(String shiftId, ProductBagMapping productBagMapping, Mill mill, boolean chakki, BigDecimal quantity, Shift shift) {
        TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndMillAndDeletedFalse(shift, shiftId, productBagMapping, mill).orElse(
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

    private List<TimeFormat> collectAllToRequestHour(LocalTime requestTime, ShiftProperties shiftProperties) {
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
        if (shiftProperties == null)
            return List.of();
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

    private LocalDateTime getFromDate(LocalDateTime requestTime, ShiftProperties shiftProperties) {
        if (shiftProperties == null)
            return requestTime;
        if (shiftProperties.isStatingShift())
            if (shiftProperties.getFromHour().getHour() <= requestTime.getHour())
                return requestTime.toLocalDate().atTime(shiftProperties.getFromHour());
            else
                return requestTime.minusDays(1).toLocalDate().atTime(shiftProperties.getFromHour());
        else {
//            requestTime = requestTime.minusDays(1); // TODO: DEBUG REQUIRED
            ShiftProperties otherShift = shiftPropertiesRepo.findByShiftNotAndDeletedFalse(shiftProperties.getShift()).orElse(new ShiftProperties());
            if (otherShift.getFromHour().getHour() <= requestTime.getHour())
                return requestTime.toLocalDate().atTime(otherShift.getFromHour());
            else
                return requestTime.minusDays(1).toLocalDate().atTime(otherShift.getFromHour());
        }
    }

    private LocalDateTime collectToDate(LocalDateTime requestTime, Shift shift) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(new ShiftProperties());
        if (shiftProperties.getFromHour().getHour() <= requestTime.getHour())
            if (shiftProperties.getFromHour().getHour() <= shiftProperties.getToHour().getHour())
                return requestTime.toLocalDate().atTime(shiftProperties.getFromHour()).plusSeconds(ChronoUnit.SECONDS.between(shiftProperties.getFromHour(), shiftProperties.getToHour()));
            else
                return requestTime.toLocalDate().atTime(shiftProperties.getFromHour()).plusSeconds(ChronoUnit.SECONDS.between(shiftProperties.getToHour(), shiftProperties.getFromHour()));
        else if (shiftProperties.getFromHour().getHour() <= shiftProperties.getToHour().getHour())
            return requestTime.minusDays(1).toLocalDate().atTime(shiftProperties.getFromHour()).plusSeconds(ChronoUnit.SECONDS.between(shiftProperties.getFromHour(), shiftProperties.getToHour()));
        else
            return requestTime.minusDays(1).toLocalDate().atTime(shiftProperties.getFromHour()).plusSeconds(ChronoUnit.SECONDS.between(shiftProperties.getToHour(), shiftProperties.getFromHour()));
    }

    private boolean isPastInformation(LocalDateTime requestTime) {
        return requestTime.toLocalDate().isBefore(LocalDateTime.now().toLocalDate());
    }

    private ProductBagMappingDTO mapFromProductBagMapping(ProductBagMapping productBagMapping) {
        ProductBagMappingDTO productBagMappingDTO = modelMapper.map(productBagMapping, ProductBagMappingDTO.class);
        productBagMappingDTO.setProduct(productService.mapFromProductEntity(productBagMapping.getProduct()));
        return productBagMappingDTO;
    }

    private List<AdjustmentReport> mapFromAdjustmentReport(List<Adjustment> adjustmentList) {
        if (adjustmentList.isEmpty()) {
            return new ArrayList<>();
        }

        List<AdjustmentReport> adjustmentReports = new ArrayList<>();

        for (Adjustment adjustment : adjustmentList) {
            String productKey = adjustment.getProduct().getProduct().getProductName() + " " + adjustment.getProduct().getBagWeight();

            AdjustmentReport adjustmentReport = adjustmentReports.stream()
                    .filter(report -> report.productName().equals(productKey))
                    .findFirst()
                    .orElse(null);

            AdjustmentDTO adjustmentDTO = modelMapper.map(adjustment, AdjustmentDTO.class);
            adjustmentDTO.setQuantity(adjustment.getQuantity());
            adjustmentDTO.setProduct(this.mapFromProductBagMapping(adjustment.getProduct()));
            adjustmentDTO.setMill(millService.mapFromEntity(adjustment.getMill()));

            if (adjustmentReport != null) {
                // Convert to a mutable list before adding
                adjustmentReport.adjustmentDetails().add(adjustmentDTO);
            } else {
                List<AdjustmentDTO> newAdjustmentList = new ArrayList<>();
                newAdjustmentList.add(adjustmentDTO);
                adjustmentReports.add(new AdjustmentReport(productKey, newAdjustmentList)); // Now using a mutable list
            }
        }

        List<AdjustmentReport> removeInformation = new ArrayList<>();
        for (AdjustmentReport adjustmentReport : adjustmentReports) {
            List<AdjustmentDTO> removeContent = new ArrayList<>();
            for (AdjustmentDTO adjustmentRequestDTO : adjustmentReport.adjustmentDetails()) {
                if (adjustmentRequestDTO.getId() == null) {
                    removeContent.add(adjustmentRequestDTO);
                }
            }
            adjustmentReport.adjustmentDetails().removeAll(removeContent);
            removeContent.clear();
            if (adjustmentReport.adjustmentDetails().isEmpty())
                removeInformation.add(adjustmentReport);
        }

        adjustmentReports.removeAll(removeInformation);

        return adjustmentReports;
    }

}
