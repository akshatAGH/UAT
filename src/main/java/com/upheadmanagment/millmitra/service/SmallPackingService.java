/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.dto.records.CollectProductionProduct;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.entity.SmallPackingTotalShiftReport;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SmallPackingService {

    private final String displayFormat = "hh:mm a";
    private final String bagWeight = "kg";

    @Autowired
    private SmallPackingRepo smallPackingRepo;
    @Autowired
    private TotalSmallPackingRepo totalSmallPackingRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ProductService productService;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private TimeFormatRepo timeFormatRepo;
    @Autowired
    private SmallPackingShiftReportRepo smallPackingShiftReportRepo;
    @Autowired
    private SmallPackingTotalShiftReportRepo smallPackingTotalShiftReportRepo;


    public SmallPackingDTO getSmallPacking() {
        List<ProductDTO> products = productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(productService::mapFromProductEntity).toList();
        Set<Double> bagWeights = productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(ProductBagMapping::getBagWeight).collect(Collectors.toSet());
        SmallPackingDTO smallPackingDTO = new SmallPackingDTO();
        smallPackingDTO.setProducts(products);
        smallPackingDTO.setBagWeights(bagWeights.stream().toList());
        smallPackingDTO.setSmallPackings(null);
        smallPackingDTO.setId(1L);
        smallPackingDTO.setCreatedAt(LocalDateTime.now());
        smallPackingDTO.setUpdatedAt(LocalDateTime.now());
        smallPackingDTO.setCreatedBy(1L);
        smallPackingDTO.setUpdatedBy(1L);
        return smallPackingDTO;
    }

    @Transactional
    public List<SmallPackingRecord> createSmallPacking(SmallPackingDTO smallPacking) throws EntityNotFoundException {
        String shiftId = getShiftIdFromTime(LocalDateTime.now());
        if (StringUtils.hasLength(shiftId))
            smallPacking.setShiftId(shiftId);
        ArrayList<SmallPacking> smallPackings = new ArrayList<>();
        for (SmallPackingRecord smallPackingRecord : smallPacking.getSmallPackings()) {

            ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(smallPackingRecord.productId()).orElseThrow(
                    () -> new EntityNotFoundException("Product SKU not found")
            );
            productBagMappingRepo.save(productBagMapping);

            List<TotalSmallPacking> totalSmallPacking = totalSmallPackingRepo.findByProductOrderByCreatedAtDesc(productBagMapping.getProduct());

            TotalSmallPacking totalSmallPackingEntity;
            if (totalSmallPacking.isEmpty()) {
                totalSmallPackingEntity = new TotalSmallPacking();
                totalSmallPackingEntity.setProduct(productBagMapping.getProduct());
                totalSmallPackingEntity.setOpening(BigDecimal.ZERO);
                totalSmallPackingEntity.setDelivery(BigDecimal.ZERO);
                totalSmallPackingEntity.setProduction(BigDecimal.ZERO);
                totalSmallPackingEntity.setClosing(BigDecimal.ZERO);
                totalSmallPackingEntity.setShiftId(smallPacking.getShiftId());
                totalSmallPackingEntity = totalSmallPackingRepo.save(totalSmallPackingEntity);
            } else {
                totalSmallPackingEntity = totalSmallPacking.get(0);
            }

            Optional<SmallPacking> existingSmallPacking = smallPackingRepo.findByProductAndTotalSmallPackingIdAndCreatedAtBetween(productBagMapping, totalSmallPackingEntity.getId(), LocalDateTime.now().minusDays(1), LocalDateTime.now());

            SmallPacking smallPackingEntity;
            if (existingSmallPacking.isEmpty()) {
                smallPackingEntity = new SmallPacking();
                smallPackingEntity.setProduct(productBagMapping);
                smallPackingEntity.setTotalSmallPackingId(totalSmallPackingRepo.findById(totalSmallPackingEntity.getId()).orElseThrow().getId());
                smallPackingEntity.setOpening(BigDecimal.ZERO);
                smallPackingEntity.setDelivery(Objects.requireNonNullElse(smallPackingRecord.delivery(), BigDecimal.ZERO));
                smallPackingEntity.setProduction(Objects.requireNonNullElse(smallPackingRecord.production(), BigDecimal.ZERO));
                smallPackingEntity.setClosing(Objects.requireNonNullElse(smallPackingEntity.getOpening(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPackingEntity.getProduction(), BigDecimal.ZERO)).subtract(Objects.requireNonNullElse(smallPackingEntity.getDelivery(), BigDecimal.ZERO)));
                smallPackingEntity = smallPackingRepo.save(smallPackingEntity);

                totalSmallPackingEntity.setProduction(Objects.requireNonNullElse(totalSmallPackingEntity.getProduction(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPackingRecord.production(), BigDecimal.ZERO)));
                totalSmallPackingEntity.setDelivery(Objects.requireNonNullElse(totalSmallPackingEntity.getDelivery(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPackingRecord.delivery(), BigDecimal.ZERO)));
                totalSmallPackingEntity.setClosing(Objects.requireNonNullElse(totalSmallPackingEntity.getOpening(), BigDecimal.ZERO)
                        .add(Objects.requireNonNullElse(totalSmallPackingEntity.getProduction(), BigDecimal.ZERO))
                        .subtract(Objects.requireNonNullElse(totalSmallPackingEntity.getDelivery(), BigDecimal.ZERO)));
                totalSmallPackingRepo.save(totalSmallPackingEntity);
            } else {
                smallPackingEntity = existingSmallPacking.get();
            }

            smallPackings.add(smallPackingEntity);
        }

        return smallPackings.stream().map(this::mapFromSmallPackingEntity).toList();

    }

    @Transactional
    public SmallPackingResponseDTO updateSmallPacking(SmallPackingResponseDTO smallPacking) throws EntityNotFoundException {
        SmallPacking smallPackingEntity = smallPackingRepo.findByIdAndDeletedFalse(smallPacking.getId()).orElseThrow(
                () -> new EntityNotFoundException("Small Packing not found")
        );
        PartialUpdateUtil.updateIfNotNull(smallPacking.getOpening(), smallPackingEntity::setOpening);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getDelivery(), smallPackingEntity::setDelivery);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getProduction(), smallPackingEntity::setProduction);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getClosing(), smallPackingEntity::setClosing);
        smallPackingRepo.save(smallPackingEntity);
        TotalSmallPacking totalSmallPackingEntity = totalSmallPackingRepo.findById(smallPackingEntity.getTotalSmallPackingId()).orElseThrow(
                () -> new EntityNotFoundException("Total Small Packing not found")
        );
        PartialUpdateUtil.updateIfNotNull(smallPacking.getOpening(), totalSmallPackingEntity::setOpening);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getDelivery(), totalSmallPackingEntity::setDelivery);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getProduction(), totalSmallPackingEntity::setProduction);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getClosing(), totalSmallPackingEntity::setClosing);
        totalSmallPackingRepo.save(totalSmallPackingEntity);
        return mapToSmallPackingResponseDTO(smallPackingEntity);
    }

    public SmallPackingRecord mapFromSmallPackingEntity(SmallPacking smallPacking) {
        ProductDTO products = productService.mapFromProductEntity(smallPacking.getProduct().getProduct());
        return new SmallPackingRecord(
                products.getId(),
                products,
                smallPacking.getProduct().getBagWeight(),
                smallPacking.getOpening(),
                Objects.requireNonNullElse(smallPacking.getOpening(), BigDecimal.ZERO)
                        .add(Objects.requireNonNullElse(smallPacking.getProduction(), BigDecimal.ZERO))
                        .subtract(Objects.requireNonNullElse(smallPacking.getDelivery(), BigDecimal.ZERO)),
                smallPacking.getProduction(),
                smallPacking.getDelivery()
        );
    }

    public SmallPackingResponseDTO mapToSmallPackingResponseDTO(SmallPacking smallPacking) {
        return modelMapper.map(smallPacking, SmallPackingResponseDTO.class);
    }

//    @Transactional
//    public ProductionDetailsDTO insertProductionDetailsForAdmin(ProductionDetailsDTO productionDetailsDTO) throws AppException, InvalidArgumentException {
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
//        String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
//        String fromHour = array[0].trim();
//        String toHour = array[1].trim();
//
//        LocalTime fromTime = LocalTime.parse(fromHour, formatter).withSecond(0);
//        LocalTime toTime = LocalTime.parse(toHour, formatter).withSecond(0);
//
//        // Fetch Shift Properties
//        ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
//                .orElseThrow(() -> new AppException("Shift properties not found for shift " + productionDetailsDTO.getShift()));
//
//        // Fetch TimeFormat using converted times
//        TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
//                .orElseThrow(() -> new AppException("Time format not found for " + productionDetailsDTO.getTimeFormat()));
//
//        for (CollectProductionProduct collectProductionProduct : productionDetailsDTO.getProductionDetails()) {
//            ProductionLine productionLine = productionLineRepo.findByIdAndDeletedFalse(collectProductionProduct.productionLineId()).orElseThrow(
//                    () -> new InvalidArgumentException("Production line not found")
//            );
//            Mill mill = millRepo.findById(productionLine.getMillId()).orElseThrow(
//                    () -> new InvalidArgumentException("Mill not found")
//            );
//
//            ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(collectProductionProduct.productId())
//                    .orElseThrow(() -> new InvalidArgumentException("Product sku not found"));
//
//
//            ShiftReport shiftReport = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(
//                    productBagMapping,
//                    productionLine,
//                    timeFormat,
//                    productionDetailsDTO.getShiftId()
//            ).orElse(ShiftReport.builder().shiftId(productionDetailsDTO.getShiftId()).build());
//            shiftReport.setShiftProperties(shiftProperties);
//            shiftReport.setTimeFormat(timeFormat);
//            shiftReport.setRemarks(productionDetailsDTO.getRemarks());
//
//            // Populate ShiftReport
//            shiftReport.setProduct(productBagMapping);
//            shiftReport.setMill(mill);
//            shiftReport.setProductionLine(productionLine);
//            shiftReport.setQuantity(collectProductionProduct.quantity());
//            shiftReport.setChakki(collectProductionProduct.chakki());
//
//            // Save ShiftReport
//            shiftReportRepo.save(shiftReport);
//
//            totalShiftInformationUpdate(productionDetailsDTO.getShiftId(),
//                    productBagMapping,
//                    mill, productionLine,
//                    collectProductionProduct.chakki(),
//                    collectProductionProduct.quantity(),
//                    shiftProperties.getShift());
//        }
//        return productionDetailsDTO;
//    }
//
//    public ProductionTableDTO getShiftReportTable(LocalDateTime localDateTime, Shift shift, String type, boolean isBackendRequest) throws InvalidArgumentException {
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
//        // Base List for columns
//        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
//        List<ProductionLine> productionLines;
//        if (isBackendRequest)
//            productionLines = productionLineRepo.findAllByDeletedFalse();
//        else {
//            productionLines = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()); // Stage 2 find all mills
//        }
//
//        /**
//         *  1. check is request past information or not
//         **/
//
//        ShiftProperties shiftProperties;
//        List<TimeFormat> timeFormats;
//        if (isPastInformation(localDateTime)) {
////            localDateTime = collectToDate(localDateTime, shift); // Map in 7 am but need end of the shift means 7 pm
//            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
//                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
//            ); // Stage 3 find shift properties
//            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
//        } else if (isBackendRequest) {
//            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
//                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
//            ); // Stage 3 find shift properties
//            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
//        } else {
////            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
//            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
//                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
//            );
//            timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
//        }
//
//        if (shiftProperties == null) {
//            throw new InvalidArgumentException("Shift properties not found for hour " + localDateTime.toLocalTime().getHour());
//        }
//        ShiftIdLog shiftIdLog;
//        if (isPastInformation(localDateTime))
//            shiftIdLog = getShiftId(localDateTime.minusSeconds(1), shiftProperties);
//        else
//            shiftIdLog = getShiftId(localDateTime, shiftProperties); // Stage 4 find shift I'd
//
//        if (productBagMappings.isEmpty()) {
//            return ProductionTableDTO.builder()
//                    .shiftId(shiftIdLog.getShiftId())
//                    .headerInformation(List.of())
//                    .bodyInformation(List.of())
//                    .footerInformation(List.of())
//                    .adjustmentRequest(List.of())
//                    .smallPacking(List.of())
//                    .shootingReport(null)
//                    .build();
//        }
//
//        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
//        // HeaderInformation
//        List<HeaderInformation> headerInformation = new ArrayList<>();
//        HeaderInformation header = HeaderInformation.builder()
//                .subHeaders(List.of())
//                .build();
//        header.setHeaderName(this.getHindiName("Hour"));
//        headerInformation.add(header);
//
//        List<ShiftReportDTO> bodyInformation = new ArrayList<>();
//
//        productBagMappings.forEach(productBagMapping -> {
//            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//            List<String> subHeaders = productionLines.stream()
//                    .map(e -> LanguageDetect.getFieldValue(e, "productionLineName"))
//                    .toList();
//            headerInformation.add(HeaderInformation.builder()
//                    .headerName(productName)
//                    .subHeaders(subHeaders)
//                    .build());
//        });
//        tableDTO.setHeaderInformation(headerInformation);
//
//        // Body Information :
//        timeFormats.forEach(timeFrame -> {
//            ShiftReportDTO shiftReport = new ShiftReportDTO();
//            List<ProductDetailsDTO> productDetails = new ArrayList<>();
//            productBagMappings.forEach(productBagMapping -> {
//                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//                List<String> reportInformation = new ArrayList<>();
//                productionLines.forEach(mill -> {
//                    ShiftReport report = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, mill, timeFrame, shiftIdLog.getShiftId()).orElse(ShiftReport.builder().build());
//                    if (report.getQuantity() != null) {
//                        if (type.equalsIgnoreCase("kgs")) {
//                            reportInformation.add(String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
//                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
//                            TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, mill)
//                                    .orElse(TotalShiftReport.builder().quantity(BigDecimal.ONE).build());
//                            if (totalShiftReport.getQuantity().compareTo(BigDecimal.ZERO) == 0) {
//                                reportInformation.add(String.valueOf(report.getQuantity()));
//                            } else {
//                                reportInformation.add(String.valueOf(report.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
//                            }
//                        } else {
//                            reportInformation.add(String.valueOf(report.getQuantity().toBigInteger()));
//                        }
//                    } else
//                        reportInformation.add("--");
//                });
//                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
//                        .products(productName)
//                        .totalWeight(reportInformation)
//                        .build();
//                productDetails.add(productDetailsDTO);
//            });
//            TimeFormatDTO timeFormatDTO = modelMapper.map(timeFrame, TimeFormatDTO.class);
//
//            shiftReport.setFirstColumnInfo(timeFrame.getFromHour().format(formatter) + " - " + timeFrame.getToHour().format(formatter));
//            shiftReport.setTimeFormat(timeFormatDTO);
//            shiftReport.setProductDetails(productDetails);
//            bodyInformation.add(shiftReport);
//        });
//
//        // Footer Information :
//        List<FooterInformation> footerInformation = new ArrayList<>();
//        FooterInformation footer = FooterInformation.builder()
//                .totalAmounts(List.of())
//                .build();
//        footer.setFooterName(this.getHindiName("Total"));
//        footerInformation.add(footer);
//        BigDecimal totalAmount = totalShiftReportRepo.findAllByShiftIdAndShiftAndDeletedFalse(shiftIdLog.getShiftId(), shiftProperties.getShift()).stream()
//                .map(TotalShiftReport::getQuantity)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        productBagMappings.forEach(productBagMapping -> {
//            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//            List<BigDecimal> total = new ArrayList<>();
//            productionLines.forEach(mill -> {
//                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, mill)
//                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
//                if (type.equalsIgnoreCase("kgs")) {
//                    total.add(totalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
//                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
//                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                        total.add(totalShiftReport.getQuantity());
//                    } else {
//                        total.add(totalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
//                    }
//                } else {
//                    total.add(totalShiftReport.getQuantity());
//                }
//            });
//            FooterInformation productDetailsDTO = FooterInformation.builder()
//                    .footerName(productName)
//                    .totalAmounts(total)
//                    .build();
//            footerInformation.add(productDetailsDTO);
//        });
//
//        // Adjustment :
//        List<FooterInformation> adjustmentInfo = new ArrayList<>();
//        FooterInformation adjustmentFooter = FooterInformation.builder()
//                .totalAmounts(List.of())
//                .build();
//        adjustmentFooter.setFooterName(this.getHindiName("Adjustment"));
//        adjustmentInfo.add(adjustmentFooter);
//        BigDecimal totalAdjustment = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog.getShiftId()).stream()
//                .map(Adjustment::getQuantity)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//        productBagMappings.forEach(productBagMapping -> {
//            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//            List<BigDecimal> total = new ArrayList<>();
//            productionLines.forEach(mill -> {
//                Adjustment adjustment = adjustmentRepo.findByShiftIdAndProductAndProductionLineInAndDeletedFalse(shiftIdLog.getShiftId(), productBagMapping, productionLines)
//                        .orElse(Adjustment.builder().quantity(BigDecimal.ZERO).build());
//                if (type.equalsIgnoreCase("kgs")) {
//                    total.add(adjustment.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
//                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
//                    if (totalAdjustment.compareTo(BigDecimal.ZERO) == 0) {
//                        total.add(adjustment.getQuantity());
//                    } else {
//                        total.add(adjustment.getQuantity().divide(totalAdjustment, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
//                    }
//                } else {
//                    total.add(adjustment.getQuantity());
//                }
//            });
//            FooterInformation adjustInformation = FooterInformation.builder()
//                    .footerName(productName)
//                    .totalAmounts(total)
//                    .build();
//            adjustmentInfo.add(adjustInformation);
//        });
//
//
//        tableDTO.setFooterInformation(footerInformation);
//
//        tableDTO.setAdjustmentInformation(adjustmentInfo);
//
//        tableDTO.setBodyInformation(bodyInformation);
//
//        List<Adjustment> adjustmentList = adjustmentRepo.findAllByShiftIdAndCreatedAtBetween(shiftIdLog.getShiftId(), localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
//        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));
//
//        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog.getShiftId()).stream().map(TotalSmallPacking::getId).collect(Collectors.toList());
//        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
//        tableDTO.setSmallPacking(smallPackings);
//
//        shootingRepo.findByShiftIdAndDeletedFalse(shiftIdLog.getShiftId()).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting)));
//
//        tableDTO.setShiftId(shiftIdLog.getShiftId());
//        return tableDTO;
//    }
//
//    public ProductionTableDTO getTotalShiftReportTable(LocalDateTime localDateTime, String type) {
//        // Base List for columns
//        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
//        List<ProductionLine> productionLines = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()); // Stage 2 find all mills
//
//        String shiftIdLog = getShiftIdFromTime(localDateTime); // Stage 4 find shift I'd
//        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
//
//        if (productBagMappings.isEmpty()) {
//            return ProductionTableDTO.builder()
//                    .shiftId(shiftIdLog)
//                    .headerInformation(List.of())
//                    .bodyInformation(List.of())
//                    .footerInformation(List.of())
//                    .adjustmentRequest(List.of())
//                    .smallPacking(List.of())
//                    .shootingReport(null)
//                    .build();
//        }
//
//        // HeaderInformation
//        List<HeaderInformation> headerInformation = new ArrayList<>();
//        HeaderInformation header = HeaderInformation.builder()
//                .subHeaders(List.of())
//                .build();
//        header.setHeaderName(this.getHindiName("Hour"));
//        headerInformation.add(header);
//
//        List<ShiftReportDTO> bodyInformation = new ArrayList<>();
//
//        productBagMappings.forEach(productBagMapping -> {
//            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//            List<String> subHeaders = productionLines.stream()
//                    .map(e -> LanguageDetect.getFieldValue(e, "productionLineName"))
//                    .toList();
//            headerInformation.add(HeaderInformation.builder()
//                    .headerName(productName)
//                    .subHeaders(subHeaders)
//                    .build());
//        });
//        tableDTO.setHeaderInformation(headerInformation);
//
//        // Body Information :
//        List.of(Shift.DAY_SHIFT, Shift.NIGHT_SHIFT).forEach(shifts -> {
//            ShiftReportDTO shiftReport = new ShiftReportDTO();
//            List<ProductDetailsDTO> productDetails = new ArrayList<>();
//            productBagMappings.forEach(productBagMapping -> {
//                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//                List<String> reportInformation = new ArrayList<>();
//                productionLines.forEach(mill -> {
//                    TotalShiftReport report = totalShiftReportRepo.findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(shiftIdLog, shifts, productBagMapping, mill).orElse(TotalShiftReport.builder().build());
//                    if (report.getQuantity() != null) {
//                        if (type.equalsIgnoreCase("kgs")) {
//                            reportInformation.add(String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
//                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
//                            BigDecimal totalAmount = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftIdLog, productBagMapping, mill).stream()
//                                    .map(TotalShiftReport::getQuantity)
//                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
//                            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                                reportInformation.add(String.valueOf(report.getQuantity()));
//                            } else {
//                                reportInformation.add(String.valueOf(report.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
//                            }
//                        } else {
//                            reportInformation.add(String.valueOf(report.getQuantity().toBigInteger()));
//                        }
//                    } else
//                        reportInformation.add("--");
//                });
//                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
//                        .products(productName)
//                        .totalWeight(reportInformation)
//                        .build();
//                productDetails.add(productDetailsDTO);
//            });
//            shiftReport.setFirstColumnInfo(getShiftInformation(shifts));
//            shiftReport.setProductDetails(productDetails);
//            bodyInformation.add(shiftReport);
//        });
//
//        // Footer Information :
//        List<FooterInformation> footerInformation = new ArrayList<>();
//        BigDecimal totalAmount = totalShiftReportRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog).stream()
//                .map(TotalShiftReport::getQuantity)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//        FooterInformation footer = FooterInformation.builder()
//                .totalAmounts(List.of())
//                .build();
//        footer.setFooterName(this.getHindiName("Total"));
//        footerInformation.add(footer);
//        productBagMappings.forEach(productBagMapping -> {
//            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
//            List<BigDecimal> total = new ArrayList<>();
//            productionLines.forEach(mill -> {
//                BigDecimal totalQuantity = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftIdLog, productBagMapping, mill).stream().map(TotalShiftReport::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
//                if (type.equalsIgnoreCase("kgs")) {
//                    total.add(totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
//                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
//                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                        total.add(totalAmount);
//                    } else {
//                        total.add(totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
//                    }
//                } else {
//                    total.add(totalQuantity);
//                }
//            });
//            FooterInformation productDetailsDTO = FooterInformation.builder()
//                    .footerName(productName)
//                    .totalAmounts(total)
//                    .build();
//            footerInformation.add(productDetailsDTO);
//        });
//        tableDTO.setFooterInformation(footerInformation);
//
//        tableDTO.setBodyInformation(bodyInformation);
//
//        List<Adjustment> adjustmentList = adjustmentRepo.findAllByShiftIdAndCreatedAtBetween(shiftIdLog, localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
//        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));
//
//        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog).stream().map(TotalSmallPacking::getId).collect(Collectors.toList());
//        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
//        tableDTO.setSmallPacking(smallPackings);
//
//        shootingRepo.findByShiftIdAndDeletedFalse(shiftIdLog).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting)));
//
//        tableDTO.setShiftId(shiftIdLog);
//        return tableDTO;
//    }
//
//
//    private boolean isEndReportInformationForShift(LocalDateTime requestTime, ShiftProperties shiftProperties) {
//        ShiftProperties currentShift = this.findShiftProperties(requestTime.toLocalTime().getHour());
//        if (currentShift == null)
//            return false;
//        return !currentShift.getShift().equals(shiftProperties.getShift());
//    }
//
    private String getShiftIdFromTime(LocalDateTime localDateTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (shiftProperties == null) {
            return null;
        }
        localDateTime = localDateTime.toLocalDate().atTime(shiftProperties.getToHour()).minusSeconds(1);
        return shiftIdLogRepo.findShiftLogByTime(localDateTime).map(ShiftIdLog::getShiftId).orElse(null);
    }

}
