/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.dto.records.AdjustmentReport;
import com.upheadmanagment.millmitra.dto.records.CollectProductionProduct;
import com.upheadmanagment.millmitra.dto.records.DownTimeInformation;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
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
import java.time.temporal.ChronoUnit;
import java.util.*;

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
    @Autowired
    private AdjustmentRepo adjustmentRepo;
    @Autowired
    private ShootingService shootingService;
    @Autowired
    private ShootingRepo shootingRepo;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private StockStatementRepo stockStatementRepo;
    @Autowired
    private ProductionLineRepo productionLineRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private SmallPackingShiftReportRepo smallPackingShiftReportRepo;
    @Autowired
    private SmallPackingTotalShiftReportRepo smallPackingTotalShiftReportRepo;
    @Autowired
    private SmallPackingRepo smallPackingRepo;
    @Autowired
    private ReprocessingRepo reprocessingRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * calculateShiftDuration - Calculates the duration of a shift in hours.
     * Logic: If the end time is before the start time, it calculates the duration across midnight; otherwise, it calculates the duration directly.
     *
     * @param from The start time of the shift.
     * @param to   The end time of the shift.
     * @return The duration of the shift in hours.
     */
    private static long calculateShiftDuration(LocalTime from, LocalTime to) {
        if (to.isBefore(from)) {
            return ChronoUnit.HOURS.between(from, LocalTime.MIDNIGHT) + ChronoUnit.HOURS.between(LocalTime.MIDNIGHT, to);
        } else {
            return ChronoUnit.HOURS.between(from, to);
        }
    }

    /**
     * getDefaultReportDisplayInfo - Retrieves default report display information.
     * Logic: Determines the current shift and its ID based on the current time.
     *
     * @return A map containing the shift ID and current shift.
     * @throws AppException If the time format or shift properties are not found.
     */
    public Map<String, Object> getDefaultReportDisplayInfo() throws AppException {
        LocalTime currentTime = LocalDateTime.now().toLocalTime().withSecond(0);
        TimeFormat timeFormat = timeFormatRepo.findFirstByToHourBeforeOrderByToHourDesc(currentTime)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.time.format.not.found", null)));
        ShiftProperties shiftProperties = this.findShiftProperties(timeFormat.getFromHour().getHour());
        if (shiftProperties == null) {
            throw new AppException(massagesUtil.languageProcess("global.shift.not.found", null));
        }
        Shift shift = shiftProperties.getShift();
        return Map.of(
                "shiftId", getShiftId(LocalDate.now().atTime(currentTime), shiftProperties).getShiftId(),
                "currentShift", shift
        );
    }

    /**
     * getProductionDetails - Retrieves production details for the current shift.
     * Logic: Fetches products, production lines, and time format for the current shift and populates the production details DTO.
     *
     * @return The production details DTO.
     * @throws AppException If the time format or shift properties are not found.
     */
    public ProductionDetailsDTO getProductionDetails() throws AppException {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        LocalTime currentTime = LocalDateTime.now().toLocalTime().withSecond(0);

        TimeFormat timeFormat = timeFormatRepo.findFirstByToHourBeforeOrderByToHourDesc(currentTime)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.time.format.not.found", null)));

        ShiftProperties shiftProperties = this.findShiftProperties(timeFormat.getFromHour().getHour());

        if (shiftProperties == null) {
            throw new AppException(massagesUtil.languageProcess("global.shift.not.found", null));
        }

        Shift shift = shiftProperties.getShift();

        List<ProductDTO> productDTOList = productsRepo.findAllByDeletedFalse().stream()
                .map(productService::mapFromProductEntity).toList();
        List<ProductionLineDTO> productionLineDTO = productionLineRepo.findAllByMillIdIn(authUserDetails.getMills())
                .stream().map(productionLine -> modelMapper.map(productionLine, ProductionLineDTO.class)).toList();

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
        productionDetailsDTO.setProductionLine(productionLineDTO);
        productionDetailsDTO.setTimeFormat(formattedFromHour + " - " + formattedToHour);
        productionDetailsDTO.setShift(shift);
        productionDetailsDTO.setRemarks(null);
        productionDetailsDTO.setProductionLine(productionLineDTO);
        productionDetailsDTO.setShiftId(getShiftId(LocalDate.now().atTime(currentTime), shiftProperties).getShiftId());

        return productionDetailsDTO;
    }

    /**
     * createProductionDetails - Creates production details for a shift.
     * Logic: Validates and saves production details, including downtime and shift reports.
     *
     * @param productionDetailsDTO The DTO containing production details.
     * @return The saved production details DTO.
     * @throws AppException             If shift or time format is not found.
     * @throws InvalidArgumentException If production line or product is not found.
     */
    @Transactional
    public ProductionDetailsDTO createProductionDetails(ProductionDetailsDTO productionDetailsDTO) throws AppException, InvalidArgumentException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
        String fromHour = array[0].trim();
        String toHour = array[1].trim();

        LocalTime fromTime = LocalTime.parse(fromHour, formatter).withSecond(0);
        LocalTime toTime = LocalTime.parse(toHour, formatter).withSecond(0);

        // Fetch Shift Properties
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.shift.not.found", null)));

        // Fetch TimeFormat using converted times
        TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.shift.not.found", null)));

        // If end shift then updates shift I'd
        if (isEndReportInformationForShift(LocalDateTime.now(), shiftProperties))
            productionDetailsDTO.setShiftId(getShiftIdFromTime(LocalDate.now().atTime(fromTime)));

        if (productionDetailsDTO.isDownTime()) {
            ShiftReport shiftReport = new ShiftReport();
            shiftReport.setShiftId(productionDetailsDTO.getShiftId());
            shiftReport.setShiftProperties(shiftProperties);
            shiftReport.setTimeFormat(timeFormat);
            if (!StringUtils.hasLength(productionDetailsDTO.getRemarks())) {
                productionDetailsDTO.setRemarks("Down Time duration is " + productionDetailsDTO.getTimeFormat() + " hours");
            }
            shiftReport.setRemarks(productionDetailsDTO.getRemarks());
            shiftReportRepo.save(shiftReport);
            return productionDetailsDTO;
        }
        for (CollectProductionProduct collectProductionProduct : productionDetailsDTO.getProductionDetails()) {
            ProductionLine productionLine = productionLineRepo.findByIdAndDeletedFalse(collectProductionProduct.productionLineId()).orElseThrow(
                    () -> new InvalidArgumentException(massagesUtil.languageProcess("global.production.line.not.found", null))
            );
            Mill mill = millRepo.findById(productionLine.getMillId()).orElseThrow(
                    () -> new InvalidArgumentException(massagesUtil.languageProcess("global.mill.notFound.message", null))
            );

            ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(collectProductionProduct.productId())
                    .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null)));

            if (productBagMapping.getProduct().isInternalBrand()) {
                SmallPackingShiftReport smallPackingShiftReport = smallPackingShiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(
                        productBagMapping,
                        productionLine,
                        timeFormat,
                        productionDetailsDTO.getShiftId()
                ).orElse(SmallPackingShiftReport.builder().shiftId(productionDetailsDTO.getShiftId()).build());
                smallPackingShiftReport.setShiftProperties(shiftProperties);
                smallPackingShiftReport.setTimeFormat(timeFormat);
                smallPackingShiftReport.setRemarks(productionDetailsDTO.getRemarks());

                // Populate ShiftReport
                smallPackingShiftReport.setProduct(productBagMapping);
                smallPackingShiftReport.setMill(mill);
                smallPackingShiftReport.setProductionLine(productionLine);
                smallPackingShiftReport.setRemarks(productionDetailsDTO.getRemarks());
                if (smallPackingShiftReport.getQuantity() != null) {
                    smallPackingTotalShiftInformationReduce(productionDetailsDTO.getShiftId(),
                            productBagMapping,
                            mill, productionLine,
                            smallPackingShiftReport.getQuantity(),
                            shiftProperties.getShift());
                }
                smallPackingShiftReport.setQuantity(collectProductionProduct.quantity());
                smallPackingShiftReport.setChakki(collectProductionProduct.chakki());

                // Save ShiftReport
                smallPackingShiftReportRepo.save(smallPackingShiftReport);

                smallPackingTotalShiftInformationUpdate(productionDetailsDTO.getShiftId(),
                        productBagMapping,
                        mill, productionLine,
                        collectProductionProduct.quantity(),
                        shiftProperties.getShift());
            } else {
                ShiftReport shiftReport = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(
                        productBagMapping,
                        productionLine,
                        timeFormat,
                        productionDetailsDTO.getShiftId()
                ).orElse(ShiftReport.builder().shiftId(productionDetailsDTO.getShiftId()).build());
                shiftReport.setShiftProperties(shiftProperties);
                shiftReport.setTimeFormat(timeFormat);
                shiftReport.setRemarks(productionDetailsDTO.getRemarks());

                // Populate ShiftReport
                shiftReport.setProduct(productBagMapping);
                shiftReport.setMill(mill);
                shiftReport.setProductionLine(productionLine);
                if (shiftReport.getQuantity() != null) {
                    totalShiftInformationReduce(productionDetailsDTO.getShiftId(),
                            productBagMapping,
                            mill, productionLine,
                            shiftReport.isChakki(),
                            shiftReport.getQuantity(),
                            shiftProperties.getShift());
                }
                shiftReport.setQuantity(collectProductionProduct.quantity());
                shiftReport.setChakki(collectProductionProduct.chakki());

                // Save ShiftReport
                shiftReportRepo.save(shiftReport);

                totalShiftInformationUpdate(productionDetailsDTO.getShiftId(),
                        productBagMapping,
                        mill, productionLine,
                        collectProductionProduct.chakki(),
                        collectProductionProduct.quantity(),
                        shiftProperties.getShift());
            }
        }

        firebaseService.sendNotification(
                "Production Details Entered",
                String.format("%s has updated the production details for %s in %s ",
                        userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(),
                        productionDetailsDTO.getTimeFormat(),
                        Objects.requireNonNullElse(
                                userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName(),
                                "--"
                        )
                ),
                "productionDetails",
                Roles.PRODUCTION_STOCK_MANAGER,
                Map.of(
                        "index", "0"
                )
        );

        return productionDetailsDTO;
    }

    /**
     * insertProductionDetailsForAdmin - Inserts production details for admin users.
     * Logic: Processes and saves production details for multiple shifts.
     *
     * @param productionDetails A list of production details DTOs.
     * @return A list of saved production details DTOs.
     * @throws AppException             If shift or time format is not found.
     * @throws InvalidArgumentException If production line or product is not found.
     */
    @Transactional
    public List<ProductionDetailsDTO> insertProductionDetailsForAdmin(List<ProductionDetailsDTO> productionDetails) throws AppException, InvalidArgumentException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        List<ProductionDetailsDTO> response = new ArrayList<>();
        for (ProductionDetailsDTO productionDetailsDTO : productionDetails) {
            String[] array = productionDetailsDTO.getTimeFormat().split("\\s*-\\s*");
            String fromHour = array[0].trim();
            String toHour = array[1].trim();

            LocalTime fromTime = LocalTime.parse(fromHour, formatter).withSecond(0);
            LocalTime toTime = LocalTime.parse(toHour, formatter).withSecond(0);

            // Fetch Shift Properties
            ShiftProperties shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(productionDetailsDTO.getShift())
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.shift.not.found", null)));

            // Fetch TimeFormat using converted times
            TimeFormat timeFormat = timeFormatRepo.findByFromHourAndToHour(fromTime, toTime)
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.shift.not.found", null)));

            for (CollectProductionProduct collectProductionProduct : productionDetailsDTO.getProductionDetails()) {
                ProductionLine productionLine = productionLineRepo.findByIdAndDeletedFalse(collectProductionProduct.productionLineId()).orElseThrow(
                        () -> new InvalidArgumentException(massagesUtil.languageProcess("global.production.line.not.found", null))
                );
                Mill mill = millRepo.findById(productionLine.getMillId()).orElseThrow(
                        () -> new InvalidArgumentException(massagesUtil.languageProcess("global.mill.not.found", null))
                );

                ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(collectProductionProduct.productId())
                        .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));


                ShiftReport shiftReport = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(
                        productBagMapping,
                        productionLine,
                        timeFormat,
                        productionDetailsDTO.getShiftId()
                ).orElse(ShiftReport.builder().shiftId(productionDetailsDTO.getShiftId()).build());
                shiftReport.setShiftProperties(shiftProperties);
                shiftReport.setTimeFormat(timeFormat);
                shiftReport.setRemarks(productionDetailsDTO.getRemarks());

                // Populate ShiftReport
                shiftReport.setProduct(productBagMapping);
                shiftReport.setMill(mill);
                shiftReport.setProductionLine(productionLine);
                if (Objects.nonNull(shiftReport.getQuantity())) {
                    totalShiftInformationReduce(productionDetailsDTO.getShiftId(),
                            productBagMapping,
                            mill, productionLine,
                            shiftReport.isChakki(),
                            shiftReport.getQuantity(),
                            shiftProperties.getShift());
                }
                shiftReport.setQuantity(collectProductionProduct.quantity());
                shiftReport.setChakki(collectProductionProduct.chakki());

                // Save ShiftReport
                shiftReportRepo.save(shiftReport);

                totalShiftInformationUpdate(productionDetailsDTO.getShiftId(),
                        productBagMapping,
                        mill, productionLine,
                        collectProductionProduct.chakki(),
                        collectProductionProduct.quantity(),
                        shiftProperties.getShift());
            }
            response.add(productionDetailsDTO);
        }
        return response;
    }

    /**
     * getShiftReportTable - Retrieves the shift report table for a specific shift.
     * Logic: Fetches and organizes shift report data into a table format.
     *
     * @param localDateTime    The date and time of the shift.
     * @param shift            The shift type (e.g., DAY_SHIFT, NIGHT_SHIFT).
     * @param type             The type of report (e.g., kgs, percentage).
     * @param isBackendRequest Whether the request is from the backend.
     * @param millId           The ID of the mill.
     * @return The shift report table DTO.
     * @throws InvalidArgumentException If the shift is not found.
     */
    public ProductionTableDTO getShiftReportTable(LocalDateTime localDateTime, Shift shift, String type, boolean isBackendRequest, Long millId) throws InvalidArgumentException, JsonProcessingException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
        List<ProductionLine> productionLines;
        List<Long> millIds;
        if (isBackendRequest) {
            productionLines = productionLineRepo.findAllByMillIdAndDeletedFalse(millId);
            millIds = List.of(millId);
        } else {
            productionLines = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()); // Stage 2 find all mills
            millIds = userAuthProvider.getUserDetails().getMills();
        }
        String millJson = objectMapper.writeValueAsString(millId);
        ShiftProperties shiftProperties;
        List<TimeFormat> timeFormats;
        if (isPastInformation(localDateTime)) {
//            localDateTime = collectToDate(localDateTime, shift); // Map in 7 am but need end of the shift means 7 pm
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else if (isBackendRequest) {
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            ); // Stage 3 find shift properties
            timeFormats = this.findAllTimeFormatsInShift(shiftProperties); // Stage 3 find all time formats
        } else {
//            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            );
            timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
        }

        if (shiftProperties == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.shift.not.found", null));
        }
        ShiftIdLog shiftIdLog;
        if (isPastInformation(localDateTime))
            shiftIdLog = getShiftId(localDateTime.minusSeconds(1), shiftProperties);
        else
            shiftIdLog = getShiftId(localDateTime, shiftProperties); // Stage 4 find shift I'd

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
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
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
                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
                List<String> reportInformation = new ArrayList<>();
                Map<Long, String> productionLineTotals = new LinkedHashMap<>();
                List<Long> productionLineIds = new ArrayList<>();
                productionLines.forEach(productionLine -> {
                    productionLineIds.add(productionLine.getId());
                    ShiftReport report = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, productionLine, timeFrame, shiftIdLog.getShiftId()).orElse(ShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        if (type.equalsIgnoreCase("kgs")) {
//                            reportInformation.add(String.valueOf(BigDecimalFormat.format(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())))));
                            productionLineTotals.put(productionLine.getId(), String.valueOf(BigDecimalFormat.format(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())))));
                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                            TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                                    .orElse(TotalShiftReport.builder().quantity(BigDecimal.ONE).build());
                            if (totalShiftReport.getQuantity().compareTo(BigDecimal.ZERO) == 0) {
//                                reportInformation.add(String.valueOf(BigDecimalFormat.format(report.getQuantity())));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(BigDecimalFormat.format(report.getQuantity())));
                            } else {
//                                reportInformation.add(String.valueOf(BigDecimalFormat.format(report.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(BigDecimalFormat.format(report.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                            }
                        } else {
//                            reportInformation.add(String.valueOf(report.getQuantity().toBigInteger()));
                            productionLineTotals.put(productionLine.getId(), String.valueOf(report.getQuantity().toBigInteger()));
                        }
                    } else {
//                        reportInformation.add("--");
                        productionLineTotals.put(productionLine.getId(), "--");
                    }
                    SmallPackingShiftReport smallPackingShiftReport = smallPackingShiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(productBagMapping, productionLine, timeFrame, shiftIdLog.getShiftId()).orElse(null);
                    if (smallPackingShiftReport != null & report.getId() == null) {
                        if (type.equalsIgnoreCase("kgs")) {
//                            reportInformation.add(String.valueOf(BigDecimalFormat.format(smallPackingShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())))));
                            productionLineTotals.put(productionLine.getId(), String.valueOf(BigDecimalFormat.format(smallPackingShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())))));
                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                            SmallPackingTotalShiftReport totalSmallPacking = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                                    .orElse(SmallPackingTotalShiftReport.builder().quantity(BigDecimal.ONE).build());
                            if (totalSmallPacking.getQuantity().compareTo(BigDecimal.ZERO) == 0) {
//                                reportInformation.add(String.valueOf(BigDecimalFormat.format(smallPackingShiftReport.getQuantity())));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(BigDecimalFormat.format(smallPackingShiftReport.getQuantity())));
                            } else {
//                                reportInformation.add(String.valueOf(BigDecimalFormat.format(smallPackingShiftReport.getQuantity().divide(totalSmallPacking.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(BigDecimalFormat.format(smallPackingShiftReport.getQuantity().divide(totalSmallPacking.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)))));
                            }
                        } else {
//                            reportInformation.add(String.valueOf(smallPackingShiftReport.getQuantity().toBigInteger()));
                            productionLineTotals.put(productionLine.getId(), String.valueOf(smallPackingShiftReport.getQuantity().toBigInteger()));
                        }
                    } else {
//                        reportInformation.add("--");
                        productionLineTotals.put(productionLine.getId(), "--");
                    }
                });
                reportInformation = new ArrayList<>(productionLineTotals.values());
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .productId(productBagMapping.getId())
                        .productionLineIds(productionLineIds)
                        .totalWeight(reportInformation.isEmpty() ? List.of("--") : reportInformation)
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
        BigDecimal totalAmount = totalShiftReportRepo.findAllByShiftIdAndShiftAndDeletedFalse(shiftIdLog.getShiftId(), shiftProperties.getShift()).stream()
                .map(TotalShiftReport::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
            Map<Long, BigDecimal> productionLineTotals = new LinkedHashMap<>();
            List<BigDecimal> total = new ArrayList<>();
            List<Long> productionLineIds = new ArrayList<>();
            productionLines.forEach(productionLine -> {
                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                productionLineIds.add(productionLine.getId());
                if (type.equalsIgnoreCase("kgs")) {
//                    total.add(totalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                    productionLineTotals.put(productionLine.getId(), totalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                        total.add(totalShiftReport.getQuantity());
                        productionLineTotals.put(productionLine.getId(), totalShiftReport.getQuantity());
                    } else {
//                        total.add(totalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                        productionLineTotals.put(productionLine.getId(), totalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                    }
                } else {
//                    total.add(totalShiftReport.getQuantity());
                    productionLineTotals.put(productionLine.getId(), totalShiftReport.getQuantity());
                }
                if (totalShiftReport.getId() == null) {
                    SmallPackingTotalShiftReport smallPackingTotalShiftReport = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                            .orElse(SmallPackingTotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
                    productionLineIds.add(productionLine.getId());
                    if (type.equalsIgnoreCase("kgs")) {
//                        total.add(smallPackingTotalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                        productionLineTotals.put(productionLine.getId(), smallPackingTotalShiftReport.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                    } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                            total.add(smallPackingTotalShiftReport.getQuantity());
                            productionLineTotals.put(productionLine.getId(), smallPackingTotalShiftReport.getQuantity());
                        } else {
//                            total.add(smallPackingTotalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                            productionLineTotals.put(productionLine.getId(), smallPackingTotalShiftReport.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                        }
                    } else {
//                        total.add(totalShiftReport.getQuantity());
                        productionLineTotals.put(productionLine.getId(), totalShiftReport.getQuantity());
                    }
                }
            });
            total = new ArrayList<>(productionLineTotals.values());
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .productionLines(productionLineIds)
                    .productId(productBagMapping.getId())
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

//        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog.getShiftId()).stream().map(TotalSmallPacking::getId).toList();
//        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
//        tableDTO.setSmallPacking(smallPackings);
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

    /**
     * getTotalShiftReportTable - Retrieves the total shift report table.
     * Logic: Fetches and organizes total shift report data for all shifts.
     *
     * @param localDateTime    The date and time of the report.
     * @param type             The type of report (e.g., kgs, percentage).
     * @param isBackendRequest Whether the request is from the backend.
     * @param millId           The ID of the mill.
     * @return The total shift report table DTO.
     */
    public ProductionTableDTO getTotalShiftReportTable(LocalDateTime localDateTime, String type, boolean isBackendRequest, Long millId) throws JsonProcessingException {
        // Base List for columns
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(isBackendRequest ? List.of(millId) : userAuthProvider.getUserDetails().getMills(), List.of()));
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
        List<ProductionLine> productionLines;
        if (isBackendRequest)
            productionLines = productionLineRepo.findAllByMillIdAndDeletedFalse(millId);
        else {
            productionLines = productionLineRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()); // Stage 2 find all mills
        }
        String shiftId = getShiftIdFromTime(localDateTime); // Stage 4 find shift I'd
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
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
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
                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
                List<String> reportInformation = new ArrayList<>();
                Map<Long, String> productionLineTotals = new LinkedHashMap<>();
                productionLines.forEach(productionLine -> {
                    TotalShiftReport report = totalShiftReportRepo.findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(shiftId, shifts, productBagMapping, productionLine).orElse(TotalShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        if (type.equalsIgnoreCase("kgs")) {
//                            reportInformation.add(String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                            productionLineTotals.put(productionLine.getId(), String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                            BigDecimal totalAmount = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine).stream()
                                    .map(TotalShiftReport::getQuantity)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                                reportInformation.add(String.valueOf(report.getQuantity()));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(report.getQuantity()));
                            } else {
//                                reportInformation.add(String.valueOf(report.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(report.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                            }
                        } else {
//                            reportInformation.add(String.valueOf(report.getQuantity().toBigInteger()));
                            productionLineTotals.put(productionLine.getId(), String.valueOf(report.getQuantity().toBigInteger()));
                        }
                    } else {
//                        reportInformation.add("--");
                        productionLineTotals.put(productionLine.getId(), "--");
                    }
                    if (report.getId() == null) {
                        SmallPackingTotalShiftReport reportForSmallPacking = smallPackingTotalShiftReportRepo.findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(shiftId, shifts, productBagMapping, productionLine).orElse(SmallPackingTotalShiftReport.builder().build());
                        if (reportForSmallPacking.getQuantity() != null) {
                            if (type.equalsIgnoreCase("kgs")) {
//                                reportInformation.add(String.valueOf(reportForSmallPacking.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(reportForSmallPacking.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                            } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                                BigDecimal totalAmount = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine).stream()
                                        .map(TotalShiftReport::getQuantity)
                                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                                if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
//                                    reportInformation.add(String.valueOf(reportForSmallPacking.getQuantity()));
                                    productionLineTotals.put(productionLine.getId(), String.valueOf(reportForSmallPacking.getQuantity()));
                                } else {
//                                    reportInformation.add(String.valueOf(reportForSmallPacking.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                                    productionLineTotals.put(productionLine.getId(), String.valueOf(reportForSmallPacking.getQuantity().divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                                }
                            } else {
//                                reportInformation.add(String.valueOf(reportForSmallPacking.getQuantity().toBigInteger()));
                                productionLineTotals.put(productionLine.getId(), String.valueOf(reportForSmallPacking.getQuantity().toBigInteger()));
                            }
                        } else
//                            reportInformation.add("--");
                            productionLineTotals.put(productionLine.getId(), "--");
                    }
                });
                reportInformation = new ArrayList<>(productionLineTotals.values());
                ProductDetailsDTO productDetailsDTO = ProductDetailsDTO.builder()
                        .products(productName)
                        .totalWeight(reportInformation)
                        .build();
                productDetails.add(productDetailsDTO);
            });
            shiftReport.setFirstColumnInfo(getShiftInformation(shifts));
            shiftReport.setProductDetails(productDetails);
            bodyInformation.add(shiftReport);
        });

        // Adjustment Information :
        ShiftReportDTO adjustmentInformation = new ShiftReportDTO();
        adjustmentInformation.setFirstColumnInfo(massagesUtil.languageProcess("global.adjustment.name", null));
        List<ProductDetailsDTO> adjustmentProductDetails = new ArrayList<>();

        // Footer Information :
        List<FooterInformation> footerInformation = new ArrayList<>();
        BigDecimal totalAmount = totalShiftReportRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .map(TotalShiftReport::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        FooterInformation footer = FooterInformation.builder()
                .totalAmounts(List.of())
                .build();
        footer.setFooterName(massagesUtil.languageProcess("global.total.name", null));
        footerInformation.add(footer);
        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
            List<BigDecimal> total = new ArrayList<>();
            Map<Long, BigDecimal> productionLineTotals = new LinkedHashMap<>();
            List<String> adjustmentProductInfo = new ArrayList<>();

            productionLines.forEach(productionLine -> {
                Adjustment adjustment = adjustmentRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine)
                        .orElse(Adjustment.builder().quantity(BigDecimal.ZERO).build());

                BigDecimal totalQuantity = totalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine)
                        .stream()
                        .map(TotalShiftReport::getQuantity)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                if (type.equalsIgnoreCase("kgs")) {
                    adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
//                    total.add(totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                    productionLineTotals.put(productionLine.getId(), totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                    BigDecimal totalAdjustment = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                            .map(Adjustment::getQuantity)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                        adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity()));
//                        total.add(totalAmount);
                        productionLineTotals.put(productionLine.getId(), totalAmount);
                    } else {
                        adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity().divide(totalAdjustment, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
//                        total.add(totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                        productionLineTotals.put(productionLine.getId(), totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                    }
                } else {
                    adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity()));
//                    total.add(totalQuantity);
                    productionLineTotals.put(productionLine.getId(), totalQuantity);
                }

                if (totalQuantity.compareTo(BigDecimal.ZERO) == 0) {
                    totalQuantity = smallPackingTotalShiftReportRepo.findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine)
                            .stream()
                            .map(SmallPackingTotalShiftReport::getQuantity)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    if (type.equalsIgnoreCase("kgs")) {
                        adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
//                        total.add(totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                        productionLineTotals.put(productionLine.getId(), totalQuantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
                    } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                        BigDecimal totalAdjustment = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                                .map(Adjustment::getQuantity)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                            adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity()));
//                            total.add(totalAmount);
                            productionLineTotals.put(productionLine.getId(), totalAmount);
                        } else {
                            adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity().divide(totalAdjustment, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
//                            total.add(totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                            productionLineTotals.put(productionLine.getId(), totalQuantity.divide(totalAmount, 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100)));
                        }
                    } else {
                        adjustmentProductInfo.add(String.valueOf(adjustment.getQuantity()));
//                        total.add(totalQuantity);
                        productionLineTotals.put(productionLine.getId(), totalQuantity);
                    }
                }
            });
            total = new ArrayList<>(productionLineTotals.values());
            ProductDetailsDTO adjustmentProductDetail = ProductDetailsDTO.builder()
                    .products(productName)
                    .totalWeight(adjustmentProductInfo)
                    .build();

            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total)
                    .build();
            footerInformation.add(productDetailsDTO);
            adjustmentProductDetails.add(adjustmentProductDetail);
        });

        adjustmentInformation.setProductDetails(adjustmentProductDetails);
        bodyInformation.add(adjustmentInformation);
        tableDTO.setFooterInformation(footerInformation);

        tableDTO.setBodyInformation(bodyInformation);

        List<Adjustment> adjustmentList = adjustmentRepo.findAllByShiftIdAndCreatedAtBetween(shiftId, localDateTime.toLocalDate().atStartOfDay(), localDateTime.toLocalDate().atTime(23, 59, 59));
        tableDTO.setAdjustmentRequest(this.mapFromAdjustmentReport(adjustmentList));

//        List<Long> totalitarianism = totalSmallPackingRepo.findAllByShiftIdAndDeletedFalse(shiftIdLog).stream().map(TotalSmallPacking::getId).collect(Collectors.toList());
//        List<SmallPackingRecord> smallPackings = smallPackingRepo.findAllByTotalSmallPackingIds(totalitarianism).stream().map(smallPackingService::mapFromSmallPackingEntity).toList();
//        tableDTO.setSmallPacking(smallPackings);
        tableDTO.setSmallPacking(List.of());

        shootingRepo.findByShiftIdAndAssociatedMillIds(shiftId, millJson).ifPresent(shooting -> tableDTO.setShootingReport(shootingService.mapFromShootingReport(shooting)));

        tableDTO.setShiftId(shiftId);
        reprocessingRepo.findByShiftId(shiftId).ifPresent(reprocessing -> tableDTO.setReprocessing(this.mapFromReprocessingEntity(reprocessing)));
        return tableDTO;
    }

    /**
     * mergeBothShift - Merges day and night shift reports into a single report.
     * Logic: Combines data from both shifts and calculates totals.
     *
     * @param nightShift  The night shift report DTO.
     * @param dayShift    The day shift report DTO.
     * @param requestTime The request time for the report.
     * @param type        The type of report (e.g., kgs, percentage).
     * @param millId      The ID of the mill.
     * @return The merged shift report DTO.
     */
    public ProductionTableDTO mergeBothShift(ProductionTableDTO nightShift, ProductionTableDTO dayShift, LocalDateTime requestTime, String type, Long millId) throws JsonProcessingException {
        ProductionTableDTO totalShiftReport = getTotalShiftReportTable(requestTime, type, true, millId);
        ProductionTableDTO response = new ProductionTableDTO();
        List<ShiftReportDTO> allShiftInformation = new ArrayList<>();
        allShiftInformation.addAll(nightShift.getBodyInformation());
        allShiftInformation.addAll(dayShift.getBodyInformation());
        response.setShiftId(dayShift.getShiftId());
        response.setHeaderInformation(dayShift.getHeaderInformation());
        response.setFooterInformation(totalShiftReport.getFooterInformation());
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

    /**
     * getChakkiShiftReportTable - Retrieves the Chakki shift report table.
     * Logic: Fetches and organizes Chakki shift report data into a table format.
     *
     * @param localDateTime The date and time of the shift.
     * @param shift         The shift type (e.g., DAY_SHIFT, NIGHT_SHIFT).
     * @param type          The type of report (e.g., kgs, percentage).
     * @return The Chakki shift report table DTO.
     * @throws InvalidArgumentException If the shift is not found.
     */
    public ProductionTableDTO getChakkiShiftReportTable(LocalDateTime localDateTime, Shift shift, String type) throws InvalidArgumentException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(displayFormat);
        // Base List for columns
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByInternalBrandFalseAndDeletedFalse(); // Stage 1 find all products
        List<ProductionLine> productionLines = productionLineRepo.findAllByDeletedFalse(); // Stage 2 find all mills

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
//            shiftProperties = this.findShiftProperties(localDateTime.toLocalTime().getHour()); // Stage 3 find shift properties
            shiftProperties = shiftPropertiesRepo.findByShiftAndDeletedFalse(shift).orElse(
                    this.findShiftProperties(localDateTime.toLocalTime().getHour())
            );
            timeFormats = this.collectAllToRequestHour(localDateTime.toLocalTime(), shiftProperties);// Stage 3 find all time formats
        }

        if (shiftProperties == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.shift.not.found", null));
        }
        ShiftIdLog shiftIdLog;
        if (isPastInformation(localDateTime))
            shiftIdLog = getShiftId(localDateTime.minusSeconds(1), shiftProperties);
        else
            shiftIdLog = getShiftId(localDateTime, shiftProperties); // Stage 4 find shift I'd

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
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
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
        timeFormats.forEach(timeFrame -> {
            ShiftReportDTO shiftReport = new ShiftReportDTO();
            List<ProductDetailsDTO> productDetails = new ArrayList<>();
            productBagMappings.forEach(productBagMapping -> {
                String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
                List<String> reportInformation = new ArrayList<>();
                productionLines.forEach(productionLine -> {
                    ShiftReport report = shiftReportRepo.findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalseAndChakkiTrue(productBagMapping, productionLine, timeFrame, shiftIdLog.getShiftId()).orElse(ShiftReport.builder().build());
                    if (report.getQuantity() != null) {
                        if (type.equalsIgnoreCase("kgs")) {
                            reportInformation.add(String.valueOf(report.getQuantity().multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
                        } else if (type.equalsIgnoreCase("PERCENTAGE")) {
                            TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalseAndChakkiTrue(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, productionLine)
                                    .orElse(TotalShiftReport.builder().quantity(BigDecimal.ONE).build());
                            if (totalShiftReport.getQuantity().compareTo(BigDecimal.ZERO) == 0) {
                                reportInformation.add(String.valueOf(report.getQuantity()));
                            } else {
                                reportInformation.add(String.valueOf(report.getQuantity().divide(totalShiftReport.getQuantity(), 3, RoundingMode.DOWN).multiply(BigDecimal.valueOf(100))));
                            }
                        } else {
                            reportInformation.add(String.valueOf(report.getQuantity()));
                        }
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
        FooterInformation footer = FooterInformation.builder()
                .totalAmounts(List.of())
                .build();
        footer.setFooterName(massagesUtil.languageProcess("global.total.name", null));
        footerInformation.add(footer);
        BigDecimal totalAmount = totalShiftReportRepo.findAllByShiftIdAndShiftAndDeletedFalseAndChakkiTrue(shiftIdLog.getShiftId(), shiftProperties.getShift()).stream()
                .map(TotalShiftReport::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        productBagMappings.forEach(productBagMapping -> {
            String productName = LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName") + " " + productBagMapping.getBagWeight() + massagesUtil.languageProcess("global.weight.name", null);
            List<BigDecimal> total = new ArrayList<>();
            productionLines.forEach(mill -> {
                TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalseAndChakkiTrue(shiftProperties.getShift(), shiftIdLog.getShiftId(), productBagMapping, mill)
                        .orElse(TotalShiftReport.builder().quantity(BigDecimal.ZERO).build());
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
            });
            FooterInformation productDetailsDTO = FooterInformation.builder()
                    .footerName(productName)
                    .totalAmounts(total)
                    .build();
            footerInformation.add(productDetailsDTO);
        });
        tableDTO.setFooterInformation(footerInformation);
        tableDTO.setBodyInformation(bodyInformation);
        tableDTO.setShiftId(shiftIdLog.getShiftId());
        return tableDTO;
    }

    /**
     * mergeBothChakkiShift - Merges day and night Chakki shift reports into a single report.
     * Logic: Combines data from both Chakki shifts and calculates totals.
     *
     * @param nightShift The night Chakki shift report DTO.
     * @param dayShift   The day Chakki shift report DTO.
     * @return The merged Chakki shift report DTO.
     */
    public ProductionTableDTO mergeBothChakkiShift(ProductionTableDTO nightShift, ProductionTableDTO dayShift) {
        ProductionTableDTO response = new ProductionTableDTO();
        List<ShiftReportDTO> allShiftInformation = new ArrayList<>();
        allShiftInformation.addAll(nightShift.getBodyInformation());
        allShiftInformation.addAll(dayShift.getBodyInformation());
        response.setShiftId(dayShift.getShiftId());
        response.setHeaderInformation(dayShift.getHeaderInformation());
        response.setFooterInformation(dayShift.getFooterInformation());
        response.setBodyInformation(allShiftInformation);
        response.setAdjustmentRequest(dayShift.getAdjustmentRequest());
        response.setSmallPacking(dayShift.getSmallPacking());
        response.setShootingReport(dayShift.getShootingReport());
        return response;
    }

    /**
     * productionPresent - Checks if production data exists for a product in a shift.
     * Logic: Verifies the existence of production data based on the shift ID.
     *
     * @param productBagMapping The product bag mapping entity.
     * @param shiftId           The ID of the shift.
     * @return True if production data exists, false otherwise.
     */
    protected boolean productionPresent(ProductBagMapping productBagMapping, String shiftId) {
        if (StringUtils.hasLength(shiftId)) {
            return totalShiftReportRepo.existsByProductAndShiftIdAndDeletedFalse(productBagMapping, shiftId);
        } else
            return true;
    }

    /**
     * totalShiftInformationUpdate - Updates total shift information for a product.
     * Logic: Adds the production quantity to the total shift report and updates stock.
     *
     * @param shiftId           The ID of the shift.
     * @param productBagMapping The product bag mapping entity.
     * @param mill              The mill entity.
     * @param productionLine    The production line entity.
     * @param chakki            Whether the product is Chakki.
     * @param quantity          The production quantity.
     * @param shift             The shift type.
     */
    @Transactional
    protected void totalShiftInformationUpdate(String shiftId, ProductBagMapping productBagMapping, Mill mill, ProductionLine productionLine, boolean chakki, BigDecimal quantity, Shift shift) {
        TotalShiftReport totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shift, shiftId, productBagMapping, productionLine).orElse(
                TotalShiftReport.builder()
                        .product(productBagMapping)
                        .mill(mill)
                        .quantity(BigDecimal.ZERO)
                        .shiftId(shiftId)
                        .shift(shift)
                        .productionLine(productionLine)
                        .chakki(chakki)
                        .build()
        );
        totalShiftReport.setQuantity(totalShiftReport.getQuantity().add(quantity));
        totalShiftReportRepo.save(totalShiftReport);
        ShiftIdLog shiftIdLog = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).orElse(
                this.getShiftId(LocalDateTime.now(), null));
        this.stockUpdate(productBagMapping, totalShiftReport.getQuantity(), shiftIdLog);
    }

    /**
     * totalShiftInformationReduce - Reduces total shift information for a product.
     * Logic: Subtracts the production quantity from the total shift report and updates stock.
     *
     * @param shiftId           The ID of the shift.
     * @param productBagMapping The product bag mapping entity.
     * @param mill              The mill entity.
     * @param productionLine    The production line entity.
     * @param chakki            Whether the product is Chakki.
     * @param quantity          The production quantity.
     * @param shift             The shift type.
     */
    @Transactional
    protected void totalShiftInformationReduce(String shiftId, ProductBagMapping productBagMapping, Mill mill, ProductionLine productionLine, boolean chakki, BigDecimal quantity, Shift shift) {
        Optional<TotalShiftReport> totalShiftReport = totalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shift, shiftId, productBagMapping, productionLine);
        if (totalShiftReport.isPresent()) {
            ShiftIdLog shiftIdLog = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).orElse(
                    this.getShiftId(LocalDateTime.now(), null));
            this.stockReduce(productBagMapping, totalShiftReport.get().getQuantity(), shiftIdLog);
            totalShiftReport.get().setQuantity(totalShiftReport.get().getQuantity().subtract(quantity));
            totalShiftReportRepo.save(totalShiftReport.get());
        }
    }

    /**
     * smallPackingTotalShiftInformationUpdate - Updates total shift information for small packing.
     * Logic: Adds the production quantity to the small packing total shift report and updates stock.
     *
     * @param shiftId           The ID of the shift.
     * @param productBagMapping The product bag mapping entity.
     * @param mill              The mill entity.
     * @param productionLine    The production line entity.
     * @param quantity          The production quantity.
     * @param shift             The shift type.
     */
    @Transactional
    protected void smallPackingTotalShiftInformationUpdate(String shiftId,
                                                           ProductBagMapping productBagMapping,
                                                           Mill mill,
                                                           ProductionLine productionLine,
                                                           BigDecimal quantity,
                                                           Shift shift) {
        SmallPackingTotalShiftReport smallPackingTotalShiftReport = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shift, shiftId, productBagMapping, productionLine)
                .orElse(SmallPackingTotalShiftReport.builder()
                        .product(productBagMapping)
                        .mill(mill)
                        .quantity(BigDecimal.ZERO)
                        .shiftId(shiftId)
                        .shift(shift)
                        .productionLine(productionLine)
                        .chakki(false)
                        .build()
                );
        smallPackingTotalShiftReport.setQuantity(smallPackingTotalShiftReport.getQuantity().add(quantity));
        smallPackingTotalShiftReportRepo.save(smallPackingTotalShiftReport);
        ShiftIdLog shiftIdLog = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).orElse(
                this.getShiftId(LocalDateTime.now(), null));
        this.smallPackingStockUpdate(productBagMapping, smallPackingTotalShiftReport.getQuantity(), shiftIdLog);
    }

    /**
     * smallPackingTotalShiftInformationReduce - Reduces total shift information for small packing.
     * Logic: Subtracts the production quantity from the small packing total shift report and updates stock.
     *
     * @param shiftId           The ID of the shift.
     * @param productBagMapping The product bag mapping entity.
     * @param mill              The mill entity.
     * @param productionLine    The production line entity.
     * @param quantity          The production quantity.
     * @param shift             The shift type.
     */
    @Transactional
    protected void smallPackingTotalShiftInformationReduce(String shiftId,
                                                           ProductBagMapping productBagMapping,
                                                           Mill mill,
                                                           ProductionLine productionLine,
                                                           BigDecimal quantity,
                                                           Shift shift) {
        Optional<SmallPackingTotalShiftReport> smallPackingTotalShiftReport = smallPackingTotalShiftReportRepo.findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(shift, shiftId, productBagMapping, productionLine);
        if (smallPackingTotalShiftReport.isPresent()) {
            ShiftIdLog shiftIdLog = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).orElse(
                    this.getShiftId(LocalDateTime.now(), null));
            this.smallPackingStockReduce(productBagMapping, smallPackingTotalShiftReport.get().getQuantity(), shiftIdLog);
            smallPackingTotalShiftReport.get().setQuantity(smallPackingTotalShiftReport.get().getQuantity().subtract(quantity));
            smallPackingTotalShiftReportRepo.save(smallPackingTotalShiftReport.get());
        }
    }

    /**
     * collectAllToRequestHour - Collects all time formats up to the requested hour.
     * Logic: Filters time formats based on the requested hour and shift properties.
     *
     * @param requestTime     The requested time.
     * @param shiftProperties The shift properties entity.
     * @return A list of time formats up to the requested hour.
     */
    protected List<TimeFormat> collectAllToRequestHour(LocalTime requestTime, ShiftProperties shiftProperties) {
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
            }
            if (timeFrame.getFromHour().getHour() >= requestTime.getHour())
                remove = true;
            if (remove) {
                removeContent.add(timeFrame);
            }

        }
        response.removeAll(removeContent);
        return response;
    }

    /**
     * findAllTimeFormatsInShift - Finds all time formats within a shift.
     * Logic: Retrieves time formats based on the shift's start and end times.
     *
     * @param shiftProperties The shift properties entity.
     * @return A list of time formats within the shift.
     */
    protected List<TimeFormat> findAllTimeFormatsInShift(ShiftProperties shiftProperties) {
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

    /**
     * findShiftProperties - Finds shift properties for a given hour.
     * Logic: Determines the shift properties based on the requested hour.
     *
     * @param requestHour The requested hour.
     * @return The shift properties entity.
     */
    protected ShiftProperties findShiftProperties(int requestHour) {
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

    /**
     * getFromDate - Determines the start time of the shift for a given request time.
     * Logic: Calculates the start time based on the shift type and request time.
     *
     * @param requestTime     The requested time.
     * @param shiftProperties The shift properties entity.
     * @return The start time of the shift.
     */
    private LocalDateTime getFromDate(LocalDateTime requestTime, ShiftProperties shiftProperties) {
        if (shiftProperties == null)
            return requestTime;
        if (shiftProperties.isStatingShift())
            if (shiftProperties.getFromHour().getHour() <= requestTime.getHour())
                return requestTime.toLocalDate().atTime(shiftProperties.getFromHour());
            else
                return requestTime.minusDays(1).toLocalDate().atTime(shiftProperties.getFromHour());
        else {
            ShiftProperties otherShift = shiftPropertiesRepo.findByShiftNotAndDeletedFalse(shiftProperties.getShift()).orElse(new ShiftProperties());
            if (otherShift.getFromHour().getHour() <= requestTime.getHour())
                return requestTime.toLocalDate().atTime(otherShift.getFromHour());
            else
                return requestTime.minusDays(1).toLocalDate().atTime(otherShift.getFromHour());
        }
    }

    /**
     * collectToDate - Determines the end time of the shift for a given request time.
     * Logic: Calculates the end time based on the shift type and request time.
     *
     * @param requestTime The requested time.
     * @param shift       The shift type.
     * @return The end time of the shift.
     */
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

    /**
     * calculateFinalShiftEndTime - Calculates the final end time of a shift.
     * Logic: Determines the end time after completing both shifts.
     *
     * @param requestTime The requested time.
     * @return The final end time of the shift.
     */
    private LocalDateTime calculateFinalShiftEndTime(LocalDateTime requestTime) {
        // Find the next shift (not the current one)
//        ShiftProperties currentShift = this.findShiftProperties(requestTime.toLocalTime().getHour());
//        if (currentShift == null) {
//            throw new RuntimeException("No shift properties found for the given time");
//        }
//        ShiftProperties otherShift = shiftPropertiesRepo.findByShiftNotAndDeletedFalse(currentShift.getShift())
//                .orElseThrow(() -> new RuntimeException("No next shift found"));
//
//        LocalDate requestDate = requestTime.toLocalDate();
//
//        // If the shift is the starting shift, return the next shift's end time
//        if (currentShift.isStatingShift()) {
//            if (currentShift.getToHour().isBefore(currentShift.getFromHour())) {
//                // Shift crosses midnight (Night Shift)
//                return requestDate.atTime(otherShift.getToHour());
//            } else {
//                // Regular shift
//                return requestDate.atTime(otherShift.getToHour()).plusDays(1);
//            }
//        } else {
//            return requestDate.atTime(currentShift.getToHour());
//        }
        LocalDateTime startingShiftTime = calculateFinalShiftStartTime(requestTime);
        ShiftProperties startingShift = shiftPropertiesRepo.findByStatingShiftTrueAndDeletedFalse()
                .orElseThrow(() -> new RuntimeException(massagesUtil.languageProcess("global.shift.not.found", null)));
        ShiftProperties endShift = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse()
                .orElseThrow(() -> new RuntimeException(massagesUtil.languageProcess("global.shift.not.found", null)));
        long startingShiftDuration = Math.abs(calculateShiftDuration(startingShift.getFromHour(), startingShift.getToHour()));
        long endShiftDuration = Math.abs(calculateShiftDuration(endShift.getFromHour(), endShift.getToHour()));

        return startingShiftTime.plusHours(startingShiftDuration + endShiftDuration).toLocalDate().atTime(endShift.getToHour());
    }

    /**
     * calculateFinalShiftStartTime - Calculates the final start time of a shift.
     * Logic: Determines the start time of the starting shift for a given request time.
     *
     * @param requestTime The requested time.
     * @return The final start time of the shift.
     */
    private LocalDateTime calculateFinalShiftStartTime(LocalDateTime requestTime) {
        // Find the starting shift (is_stating_shift = 1)
        ShiftProperties startingShift = shiftPropertiesRepo.findByStatingShiftTrueAndDeletedFalse()
                .orElseThrow(() -> new RuntimeException(massagesUtil.languageProcess("global.shift.not.found", null)));

        LocalDateTime startingShiftStartTime = requestTime.toLocalDate().atTime(startingShift.getFromHour());
        if (requestTime.isBefore(startingShiftStartTime)) {
            return startingShiftStartTime.minusDays(1);
        } else {
            return startingShiftStartTime;
        }
//        LocalDate requestDate = requestTime.toLocalDate();
//
//        // Check if the request time belongs to the starting shift
//        if (requestTime.toLocalTime().isAfter(startingShift.getFromHour()) ||
//                requestTime.toLocalTime().equals(startingShift.getFromHour())) {
//            return requestDate.atTime(startingShift.getFromHour());
//        } else {
//            // If request time is in the other shift, return the previous day's starting shift time
//            return requestDate.minusDays(1).atTime(startingShift.getFromHour());
//        }
    }

    /**
     * isPastInformation - Checks if the request time is for past information.
     * Logic: Compares the request time with the current date.
     *
     * @param requestTime The requested time.
     * @return True if the request time is in the past, false otherwise.
     */
    protected boolean isPastInformation(LocalDateTime requestTime) {
        return requestTime.toLocalDate().isBefore(LocalDateTime.now().toLocalDate());
    }

    /**
     * mapFromProductBagMapping - Maps a product bag mapping entity to a DTO.
     * Logic: Converts the entity to a DTO and maps its product details.
     *
     * @param productBagMapping The product bag mapping entity.
     * @return The product bag mapping DTO.
     */
    protected ProductBagMappingDTO mapFromProductBagMapping(ProductBagMapping productBagMapping) {
        ProductBagMappingDTO productBagMappingDTO = modelMapper.map(productBagMapping, ProductBagMappingDTO.class);
        productBagMappingDTO.setProduct(productService.mapFromProductEntity(productBagMapping.getProduct()));
        return productBagMappingDTO;
    }

    /**
     * mapFromAdjustmentReport - Maps a list of adjustment entities to adjustment reports.
     * Logic: Groups adjustments by product and maps them to adjustment reports.
     *
     * @param adjustmentList The list of adjustment entities.
     * @return A list of adjustment reports.
     */
    protected List<AdjustmentReport> mapFromAdjustmentReport(List<Adjustment> adjustmentList) {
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
            adjustmentDTO.setMill(millService.mapFromMillEntity(adjustment.getMill()));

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

    /**
     * getShiftId - Retrieves or creates a shift ID log for a given time.
     * Logic: Finds an existing shift ID log or creates a new one based on the time.
     *
     * @param localDateTime   The date and time of the shift.
     * @param shiftProperties The shift properties entity.
     * @return The shift ID log entity.
     */
    protected ShiftIdLog getShiftId(LocalDateTime localDateTime, ShiftProperties shiftProperties) {
        Optional<ShiftIdLog> shiftIdLog = shiftIdLogRepo.findShiftLogByTime(localDateTime);
        if (shiftIdLog.isPresent()) {
            return shiftIdLog.get();
        } else {
            ShiftIdLog newShiftLog = ShiftIdLog.builder()
                    .startTime(calculateFinalShiftStartTime(localDateTime))
//                        .endTime(localDateTime.toLocalDate().atTime(shiftProperties.getToHour()).minusSeconds(1))
                    .endTime(calculateFinalShiftEndTime(localDateTime).minusSeconds(1))
                    .build();
            return shiftIdLogRepo.save(newShiftLog);
        }
    }

    /**
     * getShiftIdFromTime - Retrieves the shift ID for a given time.
     * Logic: Finds the shift ID log based on the time.
     *
     * @param localDateTime The date and time of the shift.
     * @return The shift ID.
     */
    protected String getShiftIdFromTime(LocalDateTime localDateTime) {
        return shiftIdLogRepo.findShiftLogByTime(localDateTime).map(ShiftIdLog::getShiftId).orElse(null);
    }

    /**
     * isEndReportInformationForShift - Checks if the request time is for the end of a shift.
     * Logic: Determines if the request time belongs to the next shift.
     *
     * @param requestTime     The requested time.
     * @param shiftProperties The shift properties entity.
     * @return True if the request time is for the end of the shift, false otherwise.
     */
    protected boolean isEndReportInformationForShift(LocalDateTime requestTime, ShiftProperties shiftProperties) {
//        List<TimeFormat> timeFormats = this.findAllTimeFormatsInShift(shiftProperties).reversed();
//        if (shiftProperties == null || timeFormats.isEmpty())
//            return false;
//        else {
//            LocalDateTime firstReportCollectTime = requestTime.toLocalDate().atTime(timeFormats.get(0).getToHour());
//            return requestTime.isBefore(firstReportCollectTime);
//        }
        ShiftProperties currentShift = this.findShiftProperties(requestTime.toLocalTime().getHour());
        if (currentShift == null)
            return false;
        return !currentShift.getShift().equals(shiftProperties.getShift());
    }

    /**
     * stockUpdate - Updates the stock statement for a product.
     * Logic: Adds the production quantity to the stock statement for the shift.
     *
     * @param productBagMapping The product bag mapping entity.
     * @param amount            The production quantity.
     * @param shiftIdLog        The shift ID log entity.
     */
    @Transactional
    protected void stockUpdate(ProductBagMapping productBagMapping, BigDecimal amount, ShiftIdLog shiftIdLog) {
        StockStatement stockStatement = stockStatementRepo.findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
                productBagMapping.getId(), shiftIdLog.getStartTime(), shiftIdLog.getEndTime()
        ).orElseGet(() -> {
            List<StockStatement> stockStatements = stockStatementRepo.findAllByProductBagMappingIdAndDeletedFalseOrderByCreatedAtDesc(productBagMapping.getId());
            BigDecimal openingStock = stockStatements.isEmpty() ? BigDecimal.ZERO :
                    Objects.requireNonNullElse(stockStatements.get(0).getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(stockStatements.get(0).getProduction(), BigDecimal.ZERO))
                            .subtract(Objects.requireNonNullElse(stockStatements.get(0).getConsumption(), BigDecimal.ZERO));
            return StockStatement.builder()
                    .opening(openingStock)
                    .productBagMappingId(productBagMapping.getId())
                    .production(BigDecimal.ZERO)
                    .build();
        });
        stockStatement.setProduction(stockStatement.getProduction().add(amount));
        stockStatementRepo.save(stockStatement);
    }

    /**
     * stockReduce - Reduces the stock statement for a product.
     * Logic: Subtracts the production quantity from the stock statement for the shift.
     *
     * @param productBagMapping The product bag mapping entity.
     * @param amount            The production quantity.
     * @param shiftIdLog        The shift ID log entity.
     */
    @Transactional
    protected void stockReduce(ProductBagMapping productBagMapping, BigDecimal amount, ShiftIdLog shiftIdLog) {
        Optional<StockStatement> stockStatement = stockStatementRepo.findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
                productBagMapping.getId(), shiftIdLog.getStartTime(), shiftIdLog.getEndTime()
        );
        if (stockStatement.isPresent()) {
            stockStatement.get().setProduction(stockStatement.get().getProduction().subtract(amount));
            stockStatementRepo.save(stockStatement.get());
        }
    }

    /**
     * smallPackingStockUpdate - Updates the stock statement for small packing.
     * Logic: Adds the production quantity to the small packing stock statement for the shift.
     *
     * @param productBagMapping The product bag mapping entity.
     * @param amount            The production quantity.
     * @param shiftIdLog        The shift ID log entity.
     */
    @Transactional
    protected void smallPackingStockUpdate(ProductBagMapping productBagMapping, BigDecimal amount, ShiftIdLog shiftIdLog) {
        SmallPacking totalSmallPacking = smallPackingRepo.findByProductAndShiftIdAndDeletedFalse(
                productBagMapping, shiftIdLog.getShiftId()
        ).orElseGet(() -> {
            List<SmallPacking> stockStatements = smallPackingRepo.findByProductOrderByCreatedAtDesc(productBagMapping);
            BigDecimal openingStock = stockStatements.isEmpty() ? BigDecimal.ZERO :
                    Objects.requireNonNullElse(stockStatements.get(0).getOpening(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(stockStatements.get(0).getProduction(), BigDecimal.ZERO))
                            .subtract(Objects.requireNonNullElse(stockStatements.get(0).getDelivery(), BigDecimal.ZERO));
            return SmallPacking.builder()
                    .shiftId(shiftIdLog.getShiftId())
                    .opening(openingStock)
                    .product(productBagMapping)
                    .production(BigDecimal.ZERO)
                    .build();
        });
        totalSmallPacking.setProduction(totalSmallPacking.getProduction().add(amount));
        smallPackingRepo.save(totalSmallPacking);
    }

    /**
     * smallPackingStockReduce - Reduces the stock statement for small packing.
     * Logic: Subtracts the production quantity from the small packing stock statement for the shift.
     *
     * @param productBagMapping The product bag mapping entity.
     * @param amount            The production quantity.
     * @param shiftIdLog        The shift ID log entity.
     */
    @Transactional
    protected void smallPackingStockReduce(ProductBagMapping productBagMapping, BigDecimal amount, ShiftIdLog shiftIdLog) {
        Optional<SmallPacking> totalSmallPacking = smallPackingRepo.findByProductAndShiftIdAndDeletedFalse(
                productBagMapping, shiftIdLog.getShiftId()
        );
        if (totalSmallPacking.isPresent()) {
            totalSmallPacking.get().setProduction(totalSmallPacking.get().getProduction().subtract(amount));
            smallPackingRepo.save(totalSmallPacking.get());

        }
    }

    /**
     * getShiftInformation - Retrieves the name of a shift.
     * Logic: Maps the shift type to its corresponding name.
     *
     * @param shift The shift type.
     * @return The name of the shift.
     */
    protected String getShiftInformation(Shift shift) {
        String key = switch (shift) {
            case DAY_SHIFT -> "global.day_shift.name";
            case NIGHT_SHIFT -> "global.night_shift.name";
        };

        return massagesUtil.languageProcess(key, null);
    }

    /**
     * getShiftIdFromTimeForAdjustment - Retrieves the shift ID for adjustments.
     * Logic: Finds the shift ID log for the previous shift based on the time.
     *
     * @param localDateTime The date and time of the adjustment.
     * @return The shift ID.
     */
    protected String getShiftIdFromTimeForAdjustment(LocalDateTime localDateTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (shiftProperties == null) {
            return null;
        }
        localDateTime = localDateTime.toLocalDate().atTime(shiftProperties.getFromHour()).minusSeconds(1);
        return shiftIdLogRepo.findShiftLogByTime(localDateTime).map(ShiftIdLog::getShiftId).orElse(null);
    }

    /**
     * mapFromReprocessingEntity - Maps a reprocessing entity to a DTO.
     * Logic: Converts the reprocessing entity to a DTO.
     *
     * @param reprocessing The reprocessing entity.
     * @return The reprocessing DTO.
     */
    protected ReprocessingDTO mapFromReprocessingEntity(Reprocessing reprocessing) {
        return modelMapper.map(reprocessing, ReprocessingDTO.class);
    }
}

/*
1. getFromDate(requestTime, shiftProperties)
Purpose:
Determines the start time of the shift to which requestTime belongs.

Logic:

If the shift is the starting shift (Night Shift):
If requestTime is after or equal to shift start, return the shift start time.
Otherwise, return the previous day's start time.
If the shift is not the starting shift (Day Shift):
Get the other shift (Night Shift).
If requestTime is after or equal to the Night Shift start, return Night Shift start time.
Otherwise, return the previous day's Night Shift start time.

Example Execution:
    |---------------------|-------------|----------|---------------------------|
    | Request Time        | Shift Type  | From Hour | Shift Start (getFromDate) |
    |---------------------|-------------|-----------|---------------------------|
    | 19-02-2025 22:40:00 | NIGHT_SHIFT | 19:00:00  | 19-02-2025 19:00:00       |
    | 20-02-2025 06:30:00 | NIGHT_SHIFT | 19:00:00  | 19-02-2025 19:00:00       |
    | 20-02-2025 10:30:00 | DAY_SHIFT   | 07:00:00  | 20-02-2025 07:00:00       |
    |---------------------|-------------|----------|---------------------------|
2. collectToDate(requestTime, shift)
Purpose:
Determines the end time of the shift.

Logic:

If fromHour ≤ requestTime:

If shift does not cross midnight, add from Hour → to-hour duration.
Else, handle the shift spanning midnight.
If from Hour is greater than requestTime:

Adjust the request date accordingly.

Example Execution:
    |---------------------|-------------|----------|---------------------------|
    | Request Time        | Shift Type  | To Hour  | Shift End (collectToDate) |
    |---------------------|-------------|----------|---------------------------|
    | 19-02-2025 22:40:00 | NIGHT_SHIFT | 07:00:00 | 20-02-2025 07:00:00       |
    | 20-02-2025 06:30:00 | NIGHT_SHIFT | 07:00:00 | 20-02-2025 07:00:00       |
    | 20-02-2025 10:30:00 | DAY_SHIFT   | 19:00:00 | 20-02-2025 19:00:00       |
    |---------------------|-------------|----------|---------------------------|
3. calculateFinalShiftEndTime(requestTime, currentShift)
Purpose:
 Find the final shift end time after completing both shifts.

Logic:

Identify the next shift (not the current one).
If it's the starting shift (Night Shift):
The final end time is the end of the next Day Shift (next day).
If it's the Day Shift, return its own end time.

Example Execution:
    |---------------------|-------------|---------------------------------------------------|
    | Request Time        | Shift Type  | Final Shift End Time (calculateFinalShiftEndTime) |
    |---------------------|-------------|---------------------------------------------------|
    | 19-02-2025 22:40:00 | NIGHT_SHIFT | 20-02-2025 19:00:00                               |
    | 20-02-2025 10:30:00 | DAY_SHIFT   | 20-02-2025 19:00:00                               |
    |---------------------|-------------|---------------------------------------------------|

4. calculateFinalShiftStartTime(requestTime)
Purpose:
 Find the final shift start time both shifts.

Logic:

Identify which shift is the starting shift (is_stating_shift = 1).
If the request time falls under the starting shift, return it from_hour as the final shift start time.
If the request time falls under the other shift, return the previous day's starting shift start time.

Example Table
    |---------------------|-------------|-------------------------------------------------------|
    | Request Time        | Shift Type  | Final Shift Start Time (calculateFinalShiftStartTime) |
    |---------------------|-------------|-------------------------------------------------------|
    | 19-02-2025 22:40:00 | NIGHT_SHIFT | 19-02-2025 19:00:00                                   |
    | 20-02-2025 10:30:00 | DAY_SHIFT   | 19-02-2025 19:00:00                                   |
    | 20-02-2025 06:30:00 | NIGHT_SHIFT | 19-02-2025 19:00:00                                   |
    | 20-02-2025 19:30:00 | NIGHT_SHIFT | 20-02-2025 19:00:00                                   |
    |---------------------|-------------|-------------------------------------------------------|
*/