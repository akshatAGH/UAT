/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.dto.records.CollectProductionProduct;
import com.upheadmanagment.millmitra.dto.records.DownTimeInformation;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.SneakyThrows;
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

    private final String displayFormat = "hh:mm a";
    private final String bagWeight = "kg";

    @Autowired
    private SmallPackingRepo smallPackingRepo;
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
    private UserAuthProvider userAuthProvider;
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
    private ReprocessingRepo reprocessingRepo;
    @Autowired
    private AdjustmentRepo adjustmentRepo;
    @Autowired
    private ShootingRepo shootingRepo;
    @Autowired
    private ShootingService shootingService;
    @Autowired
    private ShiftReportRepo shiftReportRepo;
    @Autowired
    private TotalShiftReportRepo totalShiftReportRepo;

    /**
     * getSmallPacking - Retrieves small packing details.
     * <p>
     * Logic: Fetches product and bag weight details, initializes a SmallPackingDTO object, and populates it with the retrieved data.
     *
     * @return SmallPackingDTO containing small packing details.
     */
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

        for (ProductionDetailsDTO productionDetailsDTO : productionDetailsDTOList) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
            String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
            String fromHour = array[0].trim();
            String toHour = array[1].trim();

            LocalTime fromTime = LocalTime.parse(fromHour, formatter).withSecond(0);
            LocalTime toTime = LocalTime.parse(toHour, formatter).withSecond(0);

            ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.shift.not.found", null)));

            TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.time.format.not.found", null)));

            if (productionService.isEndReportInformationForShift(LocalDateTime.now(), shiftProperties)) {
                productionDetailsDTO.setShiftId(productionService.getShiftIdFromTime(LocalDate.now().atTime(fromTime)));
            }

            if (productionDetailsDTO.isDownTime()) {
                SmallPackingShiftReport smallPackingShiftReport = new SmallPackingShiftReport();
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
    public ProductionTableDTO getSmallPackingReportTable(LocalDateTime localDateTime, Shift shift, String type, boolean isBackendRequest, Long millId) throws InvalidArgumentException, JsonProcessingException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse(); // Stage 1 find all products
        List<ProductionLine> productionLines;

        List<Long> millIds;
        if (isBackendRequest) {
            productionLines = productionLineRepo.findAllByMillIdAndDeletedFalse(millId);
            millIds = List.of(millId);
        } else {
            productionLines = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()); // Stage 2 find all mills
            millIds = userAuthProvider.getUserDetails().getMills();
        }
        /**
         *  1. check is request past information or not
         **/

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
                    .headerInformation(List.of())
                    .bodyInformation(List.of())
                    .footerInformation(List.of())
                    .adjustmentRequest(List.of())
                    .smallPacking(List.of())
                    .shootingReport(null)
                    .build();
        }

        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation
        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        HeaderInformation header = HeaderInformation.builder()
                .subHeaders(List.of())
                .build();
        header.setHeaderName(massagesUtil.languageProcess("global.hour.name", null));
        headerInformation.add(header);

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
            List<String> subHeaders = productionLines.stream()
                    .map(e -> LanguageDetect.getFieldValue(e, "productionLineName"))
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders.isEmpty() ? List.of("--") : subHeaders)
                    .build());
        });
        tableDTO.setHeaderInformation(headerInformation);

        // Body Information :
        timeFormats.forEach(timeFrame -> {
            ShiftReportDTO shiftReport = new ShiftReportDTO();
            List<ProductDetailsDTO> productDetails = new ArrayList<>();
            productBagMappings.forEach(productBagMapping -> {
                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
                List<String> reportInformation = new ArrayList<>();
                List<Long> productLineIds = new ArrayList<>();
                productionLines.forEach(productionLine -> {
                    productLineIds.add(productionLine.getId());
                    SmallPackingShiftReport report = smallPackingShiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, productionLine, timeFrame, shiftIdLog.getShiftId()).orElse(SmallPackingShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        if (type.equalsIgnoreCase("kgs")) {
                            reportInformation.add(String.valueOf(BigDecimalFormat.format(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())))));
                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                            SmallPackingTotalShiftReport totalShiftReport = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                                    .orElse(SmallPackingTotalShiftReport.builder().quantity(BigDecimal.ONE).build());
                            if (totalShiftReport.getQuantity().compareTo(BigDecimal.ZERO) == 0) {
                                reportInformation.add(String.valueOf(BigDecimalFormat.format(report.getQuantity())));
                            } else {
                                reportInformation.add(String.valueOf(BigDecimalFormat.format(report.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                            }
                        } else {
                            reportInformation.add(String.valueOf((report.getQuantity().toBigInteger())));
                        }
                    } else {
                        reportInformation.add("--");
                    }

                    if (report.getId() == null) {
                        ShiftReport shiftReportGenaralProduct = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, productionLine, timeFrame, shiftIdLog.getShiftId()).orElse(ShiftReport.builder().build());
                        if (shiftReportGenaralProduct.getQuantity() != null) {
                            if (type.equalsIgnoreCase("kgs")) {
                                reportInformation.add(String.valueOf(BigDecimalFormat.format(shiftReportGenaralProduct.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())))));
                            } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ONE).build());
                                if (totalShiftReport.getQuantity().compareTo(BigDecimal.ZERO) == 0) {
                                    reportInformation.add(String.valueOf(BigDecimalFormat.format(shiftReportGenaralProduct.getQuantity())));
                                } else {
                                    reportInformation.add(String.valueOf(BigDecimalFormat.format(shiftReportGenaralProduct.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                                }
                            } else {
                                reportInformation.add(String.valueOf((shiftReportGenaralProduct.getQuantity().toBigInteger())));
                            }
                        } else {
                            reportInformation.add("--");
                        }
                    }
                });
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation.isEmpty() ? List.of("--") : reportInformation)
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
        FooterInformation footer = FooterInformation.builder()
                .totalAmounts(List.of())
                .build();
        footer.setFooterName(massagesUtil.languageProcess("global.total.name", null));
        footerInformation.add(footer);
        BigDecimal totalAmount = smallPackingTotalShiftReportRepo.findAllByShiftIdAndShiftAndDeletedFalse(shiftIdLog.getShiftId(), shiftProperties.getShift()).stream()
                .map(SmallPackingTotalShiftReport::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
            List<BigDecimal> total = new ArrayList<>();
            productionLines.forEach(productionLine -> {
                SmallPackingTotalShiftReport totalShiftReport = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                        .orElse(SmallPackingTotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                if (type.equalsIgnoreCase("kgs")) {
                    total.add(totalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                        total.add(totalShiftReport.getQuantity());
                    } else {
                        total.add(totalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                    }
                } else {
                    total.add(totalShiftReport.getQuantity());
                }
                if (totalShiftReport.getId() == null) {
                    TotalShiftReport totalShiftReportForGenralProduct = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                            .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                    if (type.equalsIgnoreCase("kgs")) {
                        total.add(totalShiftReportForGenralProduct.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                    } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                            total.add(totalShiftReportForGenralProduct.getQuantity());
                        } else {
                            total.add(totalShiftReportForGenralProduct.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                        }
                    } else {
                        total.add(totalShiftReportForGenralProduct.getQuantity());
                    }
                }
            });
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total.isEmpty() ? List.of(BigDecimal.ZERO) : total)
                    .build();
            footerInformation.add(productDetailsDTO);
        });

        // Adjustment :
        List<FooterInformation> adjustmentInfo = new ArrayList<>();
        FooterInformation adjustmentFooter = FooterInformation.builder()
                .totalAmounts(List.of())
                .build();
        adjustmentFooter.setFooterName(massagesUtil.languageProcess("global.adjustment.name", null));
        adjustmentInfo.add(adjustmentFooter);
        BigDecimal totalAdjustment = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog.getShiftId()).stream()
                .map(Adjustment::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
            List<BigDecimal> total = new ArrayList<>();
            List<Long> productionLineList = new ArrayList<>();
            productionLines.forEach(productionLine -> {
                productionLineList.add(productionLine.getId());
                Adjustment adjustment = adjustmentRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftIdLog.getShiftId(), productBagMapping, productionLine)
                        .orElse(Adjustment.builder().quantity(BigDecimal.ZERO).build());
                if (type.equalsIgnoreCase("kgs")) {
                    total.add(adjustment.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                    if (totalAdjustment.compareTo(BigDecimal.ZERO) == 0) {
                        total.add(adjustment.getQuantity());
                    } else {
                        total.add(adjustment.getQuantity().divide(totalAdjustment, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                    }
                } else {
                    total.add(adjustment.getQuantity());
                }
            });
            FooterInformation adjustInformation = FooterInformation.builder()
                    .productId(productBagMapping.getId())
                    .productionLines(productionLineList)
                    .footerName(productName)
                    .totalAmounts(total.isEmpty() ? List.of(BigDecimal.ZERO) : total)
                    .build();
            adjustmentInfo.add(adjustInformation);
        });

        tableDTO.setFooterInformation(footerInformation);
        tableDTO.setAdjustmentInformation(adjustmentInfo);
        tableDTO.setBodyInformation(bodyInformation);

        List<Adjustment> adjustmentList = adjustmentRepo.findAllByShiftIdAndCreatedAtBetween(shiftIdLog.getShiftId(), localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));
        String millJson = objectMapper.writeValueAsString(millId);
        tableDTO.setSmallPacking(List.of());
        List<DownTimeInformation> downTimeInformationForSmallPacking = collectDownTimeInfoForSmallPacking(timeFormats, shiftIdLog.getShiftId(), millIds);
        List<DownTimeInformation> downTimeInformationForGenaralProduct = collectDownTimeInfoForGenaralProduct(timeFormats, shiftIdLog.getShiftId(), millIds);
        List<DownTimeInformation> collectDownTimeInformationFormat = new ArrayList<>();
        if (!downTimeInformationForSmallPacking.isEmpty()) {
            collectDownTimeInformationFormat.addAll(downTimeInformationForSmallPacking);
        }
        if (!downTimeInformationForGenaralProduct.isEmpty()) {
            collectDownTimeInformationFormat.addAll(downTimeInformationForGenaralProduct);
        }
        tableDTO.setDownTimeInformation(collectDownTimeInformationFormat);
        shootingRepo.findByShiftIdAndAssociatedMillIds(shiftIdLog.getShiftId(), millJson).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting)));

        tableDTO.setShiftId(shiftIdLog.getShiftId());
        reprocessingRepo.findByShiftId(shiftIdLog.getShiftId()).ifPresent(reprocessing -> tableDTO.setReprocessing(this.mapFromReprocessingEntity(reprocessing)));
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
    @SneakyThrows
    public List<DownTimeInformation> collectDownTimeInfoForSmallPacking(List<TimeFormat> timeFormats, String shiftId, List<Long> millIds) {
        List<Long> timeFormatIds = timeFormats.stream().map(TimeFormat::getId).toList();
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millIds, List.of()));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        return smallPackingShiftReportRepo.findAllByTimeFormatInAndShiftIdAndMillIdAndDeletedFalse(timeFormatIds, shiftId, millJson).stream().filter(e -> StringUtils.hasLength(e.getRemarks())).map(
                e -> {
                    TimeFormatDTO timeFormatDTO = modelMapper.map(e.getTimeFormat(), TimeFormatDTO.class);
                    return new DownTimeInformation(
                            e.getTimeFormat().getFromHour().format(formatter) + " - " + e.getTimeFormat().getToHour().format(formatter),
                            timeFormatDTO,
                            e.getRemarks()
                    );
                }
        ).toList();
    }

    @SneakyThrows
    public List<DownTimeInformation> collectDownTimeInfoForGenaralProduct(List<TimeFormat> timeFormats, String shiftId, List<Long> millIds) {
        List<Long> timeFormatIds = timeFormats.stream().map(TimeFormat::getId).toList();
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millIds, List.of()));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        return shiftReportRepo.findAllByTimeFormatInAndShiftIdAndMillIdAndDeletedFalse(timeFormatIds, shiftId, millJson).stream().filter(e -> StringUtils.hasLength(e.getRemarks())).map(
                e -> {
                    TimeFormatDTO timeFormatDTO = modelMapper.map(e.getTimeFormat(), TimeFormatDTO.class);
                    return new DownTimeInformation(
                            e.getTimeFormat().getFromHour().format(formatter) + " - " + e.getTimeFormat().getToHour().format(formatter),
                            timeFormatDTO,
                            e.getRemarks()
                    );
                }
        ).toList();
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
    public ProductionTableDTO getTotalSmallPackingReportTable(LocalDateTime localDateTime, String type, boolean isBackendRequest, Long millId) throws JsonProcessingException {
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse(); // Stage 1 find all products
        List<ProductionLine> productionLines; // Stage 2 find all mills

        if (isBackendRequest)
            productionLines = productionLineRepo.findAllByMillIdAndDeletedFalse(millId);
        else {
            productionLines = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()); // Stage 2 find all mills
        }
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(isBackendRequest ? List.of(millId) : userAuthProvider.getUserDetails().getMills(), List.of()));
        String shiftId = productionService.getShiftIdFromTime(localDateTime); // Stage 4 find shift I'd
        ProductionTableDTO tableDTO = new ProductionTableDTO(); // TableInformation

        if (productBagMappings.isEmpty()) {
            return ProductionTableDTO.builder()
                    .shiftId(shiftId)
                    .headerInformation(List.of())
                    .bodyInformation(List.of())
                    .footerInformation(List.of())
                    .adjustmentRequest(List.of())
                    .smallPacking(List.of())
                    .shootingReport(null)
                    .build();
        }

        // HeaderInformation
        List<HeaderInformation> headerInformation = new ArrayList<>();
        HeaderInformation header = HeaderInformation.builder()
                .subHeaders(List.of())
                .build();
        header.setHeaderName(massagesUtil.languageProcess("global.hour.name", null));
        headerInformation.add(header);

        List<ShiftReportDTO> bodyInformation = new ArrayList<>();

        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
            List<String> subHeaders = productionLines.stream()
                    .map(e -> LanguageDetect.getFieldValue(e, "productionLineName"))
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders)
                    .build());
        });
        tableDTO.setHeaderInformation(headerInformation);

        // Body Information :
        List.of(Shift.DAY_SHIFT, Shift.NIGHT_SHIFT).forEach(shifts -> {
            ShiftReportDTO shiftReport = new ShiftReportDTO();
            List<ProductDetailsDTO> productDetails = new ArrayList<>();
            productBagMappings.forEach(productBagMapping -> {
                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
                List<String> reportInformation = new ArrayList<>();
                productionLines.forEach(mill -> {
                    SmallPackingTotalShiftReport report = smallPackingTotalShiftReportRepo.findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(shiftId, shifts, productBagMapping, mill)
                            .orElse(SmallPackingTotalShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        if (type.equalsIgnoreCase("kgs")) {
                            reportInformation.add(String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                            BigDecimal totalAmount = smallPackingTotalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, mill).stream()
                                    .map(SmallPackingTotalShiftReport::getQuantity)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                                reportInformation.add(String.valueOf(report.getQuantity()));
                            } else {
                                reportInformation.add(String.valueOf(report.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                            }
                        } else {
                            reportInformation.add(String.valueOf(report.getQuantity().toBigInteger()));
                        }
                    } else {
                        reportInformation.add("--");
                    }

                    if (report.getId() == null) {
                        TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(shiftId, shifts, productBagMapping, mill)
                                .orElse(TotalShiftReport.builder().build());
                        if (totalShiftReport.getQuantity() != null) {
                            if (type.equalsIgnoreCase("kgs")) {
                                reportInformation.add(String.valueOf(totalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                            } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                                BigDecimal totalAmount = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, mill).stream()
                                        .map(TotalShiftReport::getQuantity)
                                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                                if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                                    reportInformation.add(String.valueOf(totalShiftReport.getQuantity()));
                                } else {
                                    reportInformation.add(String.valueOf(totalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                                }
                            } else {
                                reportInformation.add(String.valueOf(report.getQuantity().toBigInteger()));
                            }
                        } else {
                            reportInformation.add("--");
                        }
                    }
                });
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation)
                        .build();
                productDetails.add(productDetailsDTO);
            });
            shiftReport.setFirstColumnInfo(productionService.getShiftInformation(shifts));
            shiftReport.setProductDetails(productDetails);
            bodyInformation.add(shiftReport);
        });

        // Footer Information :
        List<FooterInformation> footerInformation = new ArrayList<>();
        BigDecimal totalAmount = smallPackingTotalShiftReportRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .map(SmallPackingTotalShiftReport::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        FooterInformation footer = FooterInformation.builder()
                .totalAmounts(List.of())
                .build();
        footer.setFooterName(massagesUtil.languageProcess("global.total.name", null));
        footerInformation.add(footer);
        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + bagWeight;
            List<BigDecimal> total = new ArrayList<>();
            productionLines.forEach(mill -> {
                BigDecimal totalQuantity = smallPackingTotalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, mill).stream()
                        .map(SmallPackingTotalShiftReport::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                if (type.equalsIgnoreCase("kgs")) {
                    total.add(totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                        total.add(totalAmount);
                    } else {
                        total.add(totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                    }
                } else {
                    total.add(totalQuantity);
                }
                if (BigDecimal.ZERO.compareTo(totalQuantity) == 0) {
                    totalQuantity = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, mill).stream()
                            .map(TotalShiftReport::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                    if (type.equalsIgnoreCase("kgs")) {
                        total.add(totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                    } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                            total.add(totalAmount);
                        } else {
                            total.add(totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                        }
                    } else {
                        total.add(totalQuantity);
                    }
                }
            });
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total)
                    .productionLines(productionLines.stream()
                            .map(ProductionLine::getId)
                            .toList())
                    .build();
            footerInformation.add(productDetailsDTO);
        });
        tableDTO.setFooterInformation(footerInformation);
        tableDTO.setBodyInformation(bodyInformation);
        tableDTO.setShiftId(shiftId);

        tableDTO.setAdjustmentInformation(List.of());

        List<Adjustment> adjustmentList = adjustmentRepo.findAllByShiftIdAndCreatedAtBetween(shiftId, localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
        tableDTO.setAdjustmentRequest(productionService.mapFromAdjustmentReport(adjustmentList));

        tableDTO.setSmallPacking(List.of());

        shootingRepo.findByShiftIdAndAssociatedMillIds(shiftId, millJson).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting)));

        reprocessingRepo.findByShiftId(shiftId).ifPresent(reprocessing -> tableDTO.setReprocessing(productionService.mapFromReprocessingEntity(reprocessing)));
        return tableDTO;
    }

    /**
     * mergeBothShift - Merges day and night shift reports.
     * <p>
     * Logic: Combines the day and night shift reports into a single report, including header, body, footer, and downtime information.
     *
     * @param nightShift  The night shift report.
     * @param dayShift    The day shift report.
     * @param requestTime The request time for the report.
     * @param type        The type of report (e.g., kgs, percentage).
     * @param millId      The ID of the mill.
     * @return ProductionTableDTO containing the merged report details.
     */
    public ProductionTableDTO mergeBothShift(ProductionTableDTO nightShift, ProductionTableDTO dayShift, LocalDateTime requestTime, String type, Long millId) throws JsonProcessingException {

        ProductionTableDTO totalProductionTable = getTotalSmallPackingReportTable(requestTime, type, true, millId);
        ProductionTableDTO response = new ProductionTableDTO();
        List<ShiftReportDTO> allShiftInformation = new ArrayList<>();
        allShiftInformation.addAll(nightShift.getBodyInformation());
        allShiftInformation.addAll(dayShift.getBodyInformation());
        response.setShiftId(dayShift.getShiftId());
        response.setHeaderInformation(dayShift.getHeaderInformation());
        response.setFooterInformation(totalProductionTable.getFooterInformation());
        response.setBodyInformation(allShiftInformation);
        response.setAdjustmentRequest(dayShift.getAdjustmentRequest());
        response.setSmallPacking(dayShift.getSmallPacking());
        response.setShootingReport(dayShift.getShootingReport());
        response.setAdjustmentInformation(dayShift.getAdjustmentInformation());
        response.setReprocessing(Objects.isNull(dayShift.getReprocessing()) ? Objects.isNull(nightShift.getReprocessing()) ? null : nightShift.getReprocessing() : dayShift.getReprocessing());

        List<DownTimeInformation> totalDownTimeInformation = new ArrayList<>();
        totalDownTimeInformation.addAll(Objects.requireNonNullElse(nightShift.getDownTimeInformation(), new ArrayList<>()));
        totalDownTimeInformation.addAll(Objects.requireNonNullElse(dayShift.getDownTimeInformation(), new ArrayList<>()));
        response.setDownTimeInformation(totalDownTimeInformation);
        return response;
    }

}
