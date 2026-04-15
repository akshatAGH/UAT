/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.request_response.production.*;
import com.upheadmanagment.millmitra.dto.request_response.production.record.DownTimeInformation;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDetailsDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.TimeFormatDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.record.CollectProductionProduct;
import com.upheadmanagment.millmitra.entity.production.SmallPackingShiftReport;
import com.upheadmanagment.millmitra.entity.production.SmallPackingTotalShiftReport;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.entity.settings.production.TimeFormat;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.production.*;
import com.upheadmanagment.millmitra.repository.setting.*;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.production.qc.ProductionQualityCheckService;
import com.upheadmanagment.millmitra.service.setting.sales.ProductService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SmallPackingService extends BaseService {

    @Autowired
    private ProductionReportHelper reportHelper;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ProductService productService;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private SmallPackingShiftReportRepo smallPackingShiftReportRepo;
    @Autowired
    private SmallPackingTotalShiftReportRepo smallPackingTotalShiftReportRepo;
    @Autowired
    private ProductionService productionService;
    @Autowired
    private ProductionLineRepo productionLineRepo;
    @Autowired
    private TimeFormatRepo timeFormatRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private SalesSaudaHelper salesSaudaHelper;
    @Autowired
    private AdjustmentRepo adjustmentRepo;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ProductionQualityCheckService productionQualityCheckService;

    /**
     * getSmallPacking - Retrieves small packing details.
     * <p>
     * Logic: Fetches product and bag weight details, initializes a SmallPackingDTO object, and populates it with the retrieved data.
     *
     * @return SmallPackingDTO containing small packing details.
     */
    public SmallPackingDTO getSmallPacking() {
        List<ProductDTO> products = productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream()
                .map(productService::mapFromProductEntity)
                .toList();
        Set<Double> bagWeights = productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse().stream()
                .map(ProductBagMapping::getBagWeight)
                .collect(Collectors.toSet());

        LocalDateTime now = LocalDateTime.now();
        SmallPackingDTO smallPackingDTO = new SmallPackingDTO();
        smallPackingDTO.setId(1L);
        smallPackingDTO.setProducts(products);
        smallPackingDTO.setBagWeights(new ArrayList<>(bagWeights));
        smallPackingDTO.setSmallPackings(null);
        smallPackingDTO.setCreatedAt(now);
        smallPackingDTO.setUpdatedAt(now);
        smallPackingDTO.setCreatedBy(1L);
        smallPackingDTO.setUpdatedBy(1L);
        return smallPackingDTO;
    }

    /**
     * createSmallPackingDetails - Creates small packing details.
     * <p>
     * Logic: Iterates through the provided production details, validates shift and time format, and saves the details to the repository.
     *
     * @param productionDetailsDTOList List of ProductionDetailsDTO containing production details.
     * @return List of updated ProductionDetailsDTO.
     * @throws AppException             If shift properties or time format is not found.
     * @throws InvalidArgumentException If production line or product is not found.
     */
    public List<ProductionDetailsDTO> createSmallPackingDetails(List<ProductionDetailsDTO> productionDetailsDTOList)
            throws AppException, InvalidArgumentException {

        List<ProductionDetailsDTO> updatedDetailsList = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(ProductionReportHelper.DISPLAY_FORMAT);

        for (ProductionDetailsDTO productionDetailsDTO : productionDetailsDTOList) {
            String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
            LocalTime fromTime = LocalTime.parse(array[0].trim(), formatter).withSecond(0);
            LocalTime toTime = LocalTime.parse(array[1].trim(), formatter).withSecond(0);

            ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.shift.not.found", null)));

            TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.time.format.not.found", null)));

            if (productionService.isEndReportInformationForShift(LocalDateTime.now(), shiftProperties)) {
                productionDetailsDTO.setShiftId(productionService.getShiftIdFromTime(LocalDate.now().atTime(fromTime)));
            }

            if (productionDetailsDTO.isDownTime()) {
                SmallPackingShiftReport smallPackingShiftReport = smallPackingShiftReportRepo
                        .findByShiftIdAndTimeFormatAndProductIsNullAndProductionLineIsNullAndDeletedFalse(productionDetailsDTO.getShiftId(), timeFormat)
                        .orElse(new SmallPackingShiftReport());
                smallPackingShiftReport.setShiftId(productionDetailsDTO.getShiftId());
                smallPackingShiftReport.setShiftProperties(shiftProperties);
                smallPackingShiftReport.setTimeFormat(timeFormat);
                smallPackingShiftReport.setRemarks(productionDetailsDTO.getRemarks());
                smallPackingShiftReportRepo.save(smallPackingShiftReport);
            } else {
                for (CollectProductionProduct collectProductionProduct : productionDetailsDTO.getProductionDetails()) {
                    ProductionLine productionLine = productionLineRepo.findByIdAndDeletedFalse(collectProductionProduct.productionLineId())
                            .orElseThrow(() -> new InvalidArgumentException(
                                    massagesUtil.languageProcess("global.production.line.not.found", null)
                            ));

                    Mill mill = millRepo.findById(productionLine.getMillId()).orElseThrow(
                            () -> new InvalidArgumentException(
                                    massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null)
                            ));

                    ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(collectProductionProduct.productId())
                            .orElseThrow(() -> new InvalidArgumentException(
                                    massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)
                            ));

                    SmallPackingShiftReport smallPackingShiftReport = smallPackingShiftReportRepo
                            .findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(
                                    productBagMapping,
                                    productionLine,
                                    timeFormat,
                                    productionDetailsDTO.getShiftId()
                            )
                            .orElse(SmallPackingShiftReport.builder()
                                    .shiftId(productionDetailsDTO.getShiftId())
                                    .build());

                    smallPackingShiftReport.setShiftProperties(shiftProperties);
                    smallPackingShiftReport.setTimeFormat(timeFormat);
                    smallPackingShiftReport.setRemarks(productionDetailsDTO.getRemarks());

                    // Populate ShiftReport
                    smallPackingShiftReport.setProduct(productBagMapping);
                    smallPackingShiftReport.setMill(mill);
                    smallPackingShiftReport.setProductionLine(productionLine);
                    if (Objects.nonNull(smallPackingShiftReport.getQuantity())) {
                        productionService.smallPackingTotalShiftInformationReduce(
                                productionDetailsDTO.getShiftId(),
                                productBagMapping,
                                mill,
                                productionLine,
                                smallPackingShiftReport.getQuantity(),
                                shiftProperties.getShift()
                        );
                    }
                    smallPackingShiftReport.setQuantity(collectProductionProduct.quantity());
                    smallPackingShiftReport.setChakki(collectProductionProduct.chakki());

                    // Save ShiftReport
                    smallPackingShiftReportRepo.save(smallPackingShiftReport);

                    productionService.smallPackingTotalShiftInformationUpdate(
                            productionDetailsDTO.getShiftId(),
                            productBagMapping,
                            mill,
                            productionLine,
                            collectProductionProduct.quantity(),
                            shiftProperties.getShift()
                    );
                }
            }

            updatedDetailsList.add(productionDetailsDTO);
        }

        return updatedDetailsList;
    }

    /**
     * getSmallPackingReportTable - Retrieves the small packing report table.
     * <p>
     * Logic: Fetches product, production line, and shift details, and constructs a report table with header, body, and footer information.
     *
     * @param localDateTime    The date and time for the report.
     * @param shift            The shift for which the report is generated.
     * @param type             The type of report (e.g., kgs, percentage).
     * @param isBackendRequest Flag indicating if the request is from the backend.
     * @param millId           The ID of the mill.
     * @return ProductionTableDTO containing the report table details.
     * @throws InvalidArgumentException If shift properties are not found.
     */
    public ProductionTableDTO getSmallPackingReportTable(LocalDateTime localDateTime,
                                                         Shift shift,
                                                         String type,
                                                         boolean isBackendRequest,
                                                         Long millId,
                                                         Boolean chakkiRequest
    ) throws InvalidArgumentException {
        DateTimeFormatter formatter = reportHelper.getDisplayFormatter();
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse();
        List<ProductionLine> productionLines = reportHelper.getProductionLines(isBackendRequest, millId, chakkiRequest);
        List<Long> millIds = reportHelper.getMillIds(isBackendRequest, millId);

        ShiftProperties shiftProperties;
        List<TimeFormat> timeFormats;
        if (productionService.isPastInformation(localDateTime)) {
//            localDateTime = collectToDate(localDateTime, shift); // Map in 7 am but need end of the shift means 7 pm
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    productionService.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = productionService.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else if (isBackendRequest) {
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    productionService.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = productionService.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else {
//            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    productionService.findShiftProperties(localDateTime.toLocalTime().getHour())
            );
            timeFormats = productionService.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
        }

        if (shiftProperties == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.shift.not.found", null));
        }
        ShiftIdLog shiftIdLog;
        if (productionService.isPastInformation(localDateTime))
            shiftIdLog = productionService.getShiftId(localDateTime.minusSeconds(1), shiftProperties);
        else
            shiftIdLog = productionService.getShiftId(localDateTime, shiftProperties); // Stage 4 find shift I'd

        if (productBagMappings.isEmpty()) {
            return ProductionTableDTO.builder()
                    .shiftId(shiftIdLog.getShiftId())
                    .referenceId(shiftIdLog.getId())
                    .headerInformation(List.of())
                    .bodyInformation(List.of())
                    .footerInformation(List.of())
                    .adjustmentRequest(List.of())
                    .smallPacking(List.of())
                    .shootingReport(reportHelper.getGlobalShootingReportWithMills(shiftIdLog.getShiftId(), millIds))
                    .build();
        }

        ProductionTableDTO tableDTO = new ProductionTableDTO();
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName(massagesUtil.languageProcess("global.hour.name", null))
                .subHeaders(List.of())
                .build());

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = reportHelper.buildProductName(productBagMapping);
            List<String> subHeaders = productionLines.stream()
                    .map(e -> LanguageDetect.getFieldValue(e, "productionLineName"))
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders.isEmpty() ? List.of(ProductionReportHelper.DEFAULT_VALUE) : subHeaders)
                    .build());
        });
        tableDTO.setHeaderInformation(headerInformation);

        // Body Information :
        timeFormats.forEach(timeFrame -> {
            ShiftReportDTO shiftReport = new ShiftReportDTO();
            List<ProductDetailsDTO> productDetails = new ArrayList<>();
            productBagMappings.forEach(productBagMapping -> {
                String productName = reportHelper.buildProductName(productBagMapping);
                List<String> reportInformation = new ArrayList<>();
                List<Long> productLineIds = new ArrayList<>();
                productionLines.forEach(productionLine -> {
                    productLineIds.add(productionLine.getId());
                    SmallPackingShiftReport report = smallPackingShiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, productionLine, timeFrame, shiftIdLog.getShiftId()).orElse(SmallPackingShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : null;
                        if (reportHelper.isTypeKgs(type)) {
                            reportInformation.add(String.valueOf(BigDecimalFormat.format(salesSaudaHelper.getWeightInKg(report.getQuantity(), bw, productBagMapping.getNoPerUnit()))));
                        } else if (reportHelper.isTypePercentage(type)) {
                            BigDecimal totalAmount = smallPackingShiftReportRepo.findAllByTimeFormatAndShiftIdAndProductionLineInAndDeletedFalse(timeFrame, shiftIdLog.getShiftId(), productionLines).stream()
                                    .filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null)
                                    .map(e -> {
                                        BigDecimal ebw = e.getProduct().getBagWeight() != null ? BigDecimal.valueOf(e.getProduct().getBagWeight()) : null;
                                        return salesSaudaHelper.getWeightInKg(e.getQuantity(), ebw, e.getProduct().getNoPerUnit());
                                    })
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                                reportInformation.add(String.valueOf(0));
                            } else {
                                reportInformation.add(String.valueOf(BigDecimalFormat.format(salesSaudaHelper.getWeightInKg(report.getQuantity(), bw, productBagMapping.getNoPerUnit())
                                        .divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                            }
                        } else {
                            reportInformation.add(String.valueOf((report.getQuantity().toBigInteger())));
                        }
                    } else
                        reportInformation.add(ProductionReportHelper.DEFAULT_VALUE);
                });
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation.isEmpty() ? List.of(ProductionReportHelper.DEFAULT_VALUE) : reportInformation)
                        .productId(productBagMapping.getId())
                        .productionLineIds(productLineIds)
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
        footerInformation.add(reportHelper.createTotalFooterHeader());

        BigDecimal totalAmount = calculateTotalAmountForShift(shiftIdLog.getShiftId(), shiftProperties.getShift(), productionLines);

        productBagMappings.forEach(productBagMapping -> {
            String productName = reportHelper.buildProductName(productBagMapping);
            List<BigDecimal> total = new ArrayList<>();
            productionLines.forEach(productionLine -> {
                SmallPackingTotalShiftReport totalShiftReport = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                        .orElse(SmallPackingTotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                total.add(reportHelper.calculateValueByType(type, totalShiftReport.getQuantity(), productBagMapping, totalAmount));
            });
            footerInformation.add(FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total.isEmpty() ? List.of(BigDecimal.ZERO) : total)
                    .build());
        });

        tableDTO.setFooterInformation(footerInformation);
        tableDTO.setAdjustmentInformation(reportHelper.getGlobalAdjustmentInformation(shiftIdLog.getShiftId(), type, productBagMappings, productionLines));
        tableDTO.setBodyInformation(bodyInformation);
        tableDTO.setAdjustmentRequest(reportHelper.getGlobalAdjustmentRequest(shiftIdLog.getShiftId(), localDateTime, productBagMappings));
        tableDTO.setSmallPacking(List.of());
        tableDTO.setDownTimeInformation(collectDownTimeInformation(timeFormats, shiftIdLog.getShiftId()));

        tableDTO.setShiftId(shiftIdLog.getShiftId());
        tableDTO.setReferenceId(shiftIdLog.getId());
        tableDTO.setQualityCheckInformation(productionQualityCheckService.getQCReportByReferenceId(shiftIdLog.getId()));
        // Feature-aware: List<ShootingDTO> when FEATURE_SHIFT_WISE_REPORT is ON; single ShootingDTO (or null) when OFF
        tableDTO.setShootingReport(reportHelper.getGlobalShootingReportWithMills(shiftIdLog.getShiftId(), millIds));
        return tableDTO;
    }

    /**
     * collectDownTimeInformation - Collects downtime information.
     * <p>
     * Logic: Retrieves downtime information for the given time formats and shift ID, and maps it to DownTimeInformation objects.
     *
     * @param timeFormats List of TimeFormat objects.
     * @param shiftId     The ID of the shift.
     * @return List of DownTimeInformation containing downtime details.
     */
    public List<DownTimeInformation> collectDownTimeInformation(List<TimeFormat> timeFormats, String shiftId) {
        DateTimeFormatter formatter = reportHelper.getDisplayFormatter();
        return smallPackingShiftReportRepo.findAllByTimeFormatInAndShiftIdAndDeletedFalse(timeFormats, shiftId).stream()
                .filter(e -> StringUtils.hasLength(e.getRemarks()))
                .map(e -> new DownTimeInformation(
                        reportHelper.formatTimeRange(e.getTimeFormat(), formatter),
                        modelMapper.map(e.getTimeFormat(), TimeFormatDTO.class),
                        e.getRemarks()
                ))
                .toList();
    }

    /**
     * getTotalSmallPackingReportTable - Retrieves the total small packing report table.
     * <p>
     * Logic: Fetches product, production line, and shift details, and constructs a total report table with header, body, and footer information.
     *
     * @param localDateTime    The date and time for the report.
     * @param type             The type of report (e.g., kgs, percentage).
     * @param isBackendRequest Flag indicating if the request is from the backend.
     * @param millId           The ID of the mill.
     * @return ProductionTableDTO containing the total report table details.
     */
    public ProductionTableDTO getTotalSmallPackingReportTable(LocalDateTime localDateTime, String type, boolean isBackendRequest, Long millId, Boolean chakkiRequest) throws JsonProcessingException {
        List<ProductionLine> productionLines = reportHelper.getProductionLines(isBackendRequest, millId, chakkiRequest);
        List<Long> millIds = reportHelper.getMillIds(isBackendRequest, millId);

        String shiftId = productionService.getShiftIdFromTime(localDateTime);
        Long referenceId = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).map(ShiftIdLog::getId).orElse(null);

        // Feature 1: Dynamic product list — only products with production data; fallback to all
        List<Long> productIdsWithData = smallPackingTotalShiftReportRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .map(r -> r.getProduct().getId())
                .distinct()
                .toList();
        List<ProductBagMapping> productBagMappings = productIdsWithData.isEmpty()
                ? productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse()
                : productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse().stream()
                        .filter(p -> productIdsWithData.contains(p.getId()))
                        .toList();

        if (productBagMappings.isEmpty()) {
            return reportHelper.buildEmptyProductionTable(shiftId, referenceId);
        }

        ProductionTableDTO tableDTO = new ProductionTableDTO();

        // HeaderInformation
        List<HeaderInformation> headerInformation = reportHelper.buildHeaderInformation(productBagMappings, productionLines, false);
        tableDTO.setHeaderInformation(headerInformation);

        // Body Information: starting shift first (order driven by statingShift config)
        List<ShiftReportDTO> bodyInformation = new ArrayList<>();
        getOrderedShifts().forEach(shift -> {
            ShiftReportDTO shiftReport = new ShiftReportDTO();
            List<ProductDetailsDTO> productDetails = new ArrayList<>();
            productBagMappings.forEach(productBagMapping -> {
                String productName = reportHelper.buildProductName(productBagMapping);
                List<String> reportInformation = new ArrayList<>();
                productionLines.forEach(productionLine -> {
                    SmallPackingTotalShiftReport report = smallPackingTotalShiftReportRepo
                            .findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(shiftId, shift, productBagMapping, productionLine)
                            .orElse(SmallPackingTotalShiftReport.builder().build());
                    reportInformation.add(reportHelper.formatReportValue(report.getQuantity(), type, productBagMapping,
                            () -> calculateTotalAmountForShiftByShift(shift, shiftId, productionLines)));
                });
                productDetails.add(ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation)
                        .build());
            });
            shiftReport.setFirstColumnInfo(productionService.getShiftInformation(shift));
            shiftReport.setProductDetails(productDetails);
            bodyInformation.add(shiftReport);
        });

        // Feature 2: Footer total = production + adjustment
        Set<Long> headerProductIds = productBagMappings.stream().map(ProductBagMapping::getId).collect(Collectors.toSet());
        BigDecimal productionTotal = smallPackingTotalShiftReportRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .filter(e -> Objects.nonNull(e.getQuantity()) && headerProductIds.contains(e.getProduct().getId()))
                .map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null ? BigDecimal.valueOf(e.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal adjustmentTotal = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .filter(a -> headerProductIds.contains(a.getProduct().getId()) && Objects.nonNull(a.getQuantity()))
                .map(a -> {
                    BigDecimal bw = a.getProduct().getBagWeight() != null ? BigDecimal.valueOf(a.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(a.getQuantity(), bw, a.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAmount = productionTotal.add(adjustmentTotal);

        List<FooterInformation> footerInformation = buildFooterInformation(productBagMappings, productionLines, shiftId, type, totalAmount);


        tableDTO.setFooterInformation(footerInformation);
        tableDTO.setBodyInformation(bodyInformation);
        tableDTO.setShiftId(shiftId);
        tableDTO.setReferenceId(referenceId);

        // Adjustment Information
        tableDTO.setAdjustmentInformation(reportHelper.getGlobalAdjustmentInformation(shiftId, type, productBagMappings, productionLines));
        tableDTO.setAdjustmentRequest(reportHelper.getGlobalAdjustmentRequest(shiftId, localDateTime, productBagMappings));
        tableDTO.setSmallPacking(List.of());

        tableDTO.setShootingReport(reportHelper.getGlobalShootingReportWithMills(shiftId, millIds));
        tableDTO.setReprocessing(reportHelper.getGlobalReprocessing(shiftId));
        tableDTO.setQualityCheckInformation(reportHelper.getGlobalQualityCheckInformation(referenceId, shiftId, productBagMappings));

        return tableDTO;
    }

    /**
     * mergeBothShift - Merges day and night shift reports.
     * <p>
     * Logic: Combines the day and night shift reports into a single report, including header, body, footer, and downtime information.
     * Global extra fields (adjustmentInformation, adjustmentRequest, shootingReport, reprocessing, qualityCheckInformation)
     * return the same data regardless of shift type (NightShift, DayShift, AllDay).
     *
     * @param nightShift  The night shift report.
     * @param dayShift    The day shift report.
     * @param requestTime The request time for the report.
     * @param type        The type of report (e.g., kgs, percentage).
     * @param millId      The ID of the mill.
     * @return ProductionTableDTO containing the merged report details.
     */
    public ProductionTableDTO mergeBothShift(ProductionTableDTO nightShift, ProductionTableDTO dayShift, LocalDateTime requestTime, String type, Long millId, Boolean chakkiReport) throws JsonProcessingException {
        ProductionTableDTO totalProductionTable = getTotalSmallPackingReportTable(requestTime, type, true, millId, chakkiReport);

        // Use the full header from dayShift (all internal-brand products) as the authoritative column list.
        // totalProductionTable uses a filtered product list (only products with actual data), so aligning
        // body rows to it produces fewer columns than the response header — causing the header/body mismatch.
        List<HeaderInformation> fullHeader = dayShift.getHeaderInformation();

        // Merge body with header alignment — starting shift comes first
        Shift startingShift = shiftPropertiesRepo.findByStatingShiftTrueAndDeletedFalse()
                .map(ShiftProperties::getShift)
                .orElse(Shift.DAY_SHIFT);
        List<ShiftReportDTO> allShiftInformation = new ArrayList<>();
        List<ProductionTableDTO> orderedShiftTables = (startingShift == Shift.NIGHT_SHIFT)
                ? List.of(nightShift, dayShift)
                : List.of(dayShift, nightShift);
        for (ProductionTableDTO shiftTable : orderedShiftTables) {
            for (ShiftReportDTO shiftInfo : shiftTable.getBodyInformation()) {
                allShiftInformation.add(reportHelper.alignShiftToHeader(shiftInfo, fullHeader));
            }
        }

        // Merge downtime information from both shifts
        List<DownTimeInformation> totalDownTimeInformation = new ArrayList<>();
        totalDownTimeInformation.addAll(Objects.requireNonNullElse(nightShift.getDownTimeInformation(), new ArrayList<>()));
        totalDownTimeInformation.addAll(Objects.requireNonNullElse(dayShift.getDownTimeInformation(), new ArrayList<>()));

        ProductionTableDTO response = new ProductionTableDTO();
        response.setShiftId(dayShift.getShiftId());
        response.setHeaderInformation(dayShift.getHeaderInformation());
        response.setFooterInformation(totalProductionTable.getFooterInformation());
        response.setBodyInformation(allShiftInformation);
        response.setSmallPacking(List.of());
        response.setDownTimeInformation(totalDownTimeInformation);

        // Global extra fields - same data regardless of shift (NightShift, DayShift, AllDay)
        // These fields are shift-independent and return the same data
        response.setAdjustmentInformation(dayShift.getAdjustmentInformation());
        response.setAdjustmentRequest(dayShift.getAdjustmentRequest());
        response.setShootingReport(dayShift.getShootingReport());
        response.setReprocessing(dayShift.getReprocessing());
        response.setQualityCheckInformation(dayShift.getQualityCheckInformation());

        return response;
    }

    // ==================== Service-Specific Helper Methods ====================

    /**
     * Builds footer information for the small packing production table
     */
    private List<FooterInformation> buildFooterInformation(List<ProductBagMapping> productBagMappings,
                                                           List<ProductionLine> productionLines, String shiftId, String type, BigDecimal totalAmount) {
        List<FooterInformation> footerInformation = new ArrayList<>();
        footerInformation.add(reportHelper.createTotalFooterHeader());

        productBagMappings.forEach(productBagMapping -> {
            List<BigDecimal> total = new ArrayList<>();
            productionLines.forEach(productionLine -> {
                BigDecimal productionQty = smallPackingTotalShiftReportRepo
                        .findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine).stream()
                        .map(SmallPackingTotalShiftReport::getQuantity)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal adjustmentQty = adjustmentRepo
                        .findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine)
                        .map(a -> Objects.requireNonNullElse(a.getQuantity(), BigDecimal.ZERO))
                        .orElse(BigDecimal.ZERO);
                total.add(reportHelper.calculateValueByType(type, productionQty.add(adjustmentQty), productBagMapping, totalAmount));
            });
            footerInformation.add(FooterInformation.builder()
                    .footerName(reportHelper.buildProductName(productBagMapping))
                    .totalAmounts(total)
                    .productionLines(productionLines.stream().map(ProductionLine::getId).toList())
                    .build());
        });

        return footerInformation;
    }


    /**
     * Calculates the total amount for a shift
     */
    private BigDecimal calculateTotalAmountForShift(String shiftId, Shift shift, List<ProductionLine> productionLines) {
        return smallPackingTotalShiftReportRepo.findAllByShiftIdAndShiftAndProductionLineInAndDeletedFalse(shiftId, shift, productionLines).stream()
                .filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null)
                .map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null ? BigDecimal.valueOf(e.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates the total amount for a shift by shift type
     */
    private BigDecimal calculateTotalAmountForShiftByShift(Shift shift, String shiftId, List<ProductionLine> productionLines) {
        return smallPackingShiftReportRepo.findAllByShiftProperties_ShiftAndShiftIdAndProductionLineInAndDeletedFalse(shift, shiftId, productionLines).stream()
                .filter(e -> Objects.nonNull(e.getQuantity()) && e.getProduct() != null)
                .map(e -> {
                    BigDecimal bw = e.getProduct().getBagWeight() != null ? BigDecimal.valueOf(e.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(e.getQuantity(), bw, e.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * getOrderedShifts - Returns the two shifts in report order: starting shift first, other shift second.
     * The order is driven by the {@code statingShift} flag on {@link ShiftProperties}.
     * Defaults to DAY_SHIFT first when no configuration is found.
     *
     * @return ordered list [startingShift, otherShift]
     */
    private List<Shift> getOrderedShifts() {
        Shift startingShift = shiftPropertiesRepo.findByStatingShiftTrueAndDeletedFalse()
                .map(ShiftProperties::getShift)
                .orElse(Shift.DAY_SHIFT);
        Shift otherShift = (startingShift == Shift.DAY_SHIFT) ? Shift.NIGHT_SHIFT : Shift.DAY_SHIFT;
        return List.of(startingShift, otherShift);
    }
}
