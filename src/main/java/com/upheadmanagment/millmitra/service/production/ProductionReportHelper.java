/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.production.*;
import com.upheadmanagment.millmitra.dto.request_response.production.record.AdjustmentReport;
import com.upheadmanagment.millmitra.dto.request_response.production.record.DownTimeInformation;
import com.upheadmanagment.millmitra.dto.request_response.setting.form.ElementTemplateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDetailsDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.TimeFormatDTO;
import com.upheadmanagment.millmitra.entity.production.Adjustment;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog;
import com.upheadmanagment.millmitra.entity.settings.production.ShiftProperties;
import com.upheadmanagment.millmitra.entity.settings.production.TimeFormat;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.repository.production.*;
import com.upheadmanagment.millmitra.repository.setting.ShiftPropertiesRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.production.qc.ProductionQualityCheckService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.ProductHelper;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import lombok.SneakyThrows;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ProductionReportHelper - Utility class containing common methods shared between
 * ProductionService and SmallPackingService for production report generation.
 * <p>
 * This class provides reusable methods for:
 * - Building product names
 * - Formatting time ranges
 * - Getting production lines and mill IDs
 * - Building empty production tables
 * - Building header and footer information
 * - Value calculations based on type (kgs, percentage, quantity)
 * - Report value formatting
 */
@Component
public class ProductionReportHelper {

    public static final String DISPLAY_FORMAT = "hh:mm a";
    public static final String DEFAULT_VALUE = "--";
    public static final String TYPE_KGS = "kgs";
    public static final String TYPE_PERCENTAGE = "PERCENTAGE";

    private static final String FEATURE_SHIFT_WISE_REPORT = "feature.shooting.shift_wise_shooting_report.enabled";

    @Autowired
    private ProductionLineRepo productionLineRepo;

    @Autowired
    private UserAuthProvider userAuthProvider;

    @Autowired
    private MassagesUtil massagesUtil;

    @Autowired
    private ProductHelper productHelper;

    @Autowired
    private SalesSaudaHelper salesSaudaHelper;

    @Autowired
    private AdjustmentRepo adjustmentRepo;
    @Autowired
    private ShootingRepo shootingRepo;
    @Autowired
    private ShootingService shootingService;
    @Autowired
    private FeatureSource featureSource;
    @Autowired
    private ReprocessingRepo reprocessingRepo;
    @Autowired
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private ProductionQualityCheckService productionQualityCheckService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ShiftReportRepo shiftReportRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    @Lazy
    private ProductionService productionService;

    /**
     * Builds a product name string from ProductBagMapping.
     * Pattern: {@code "[SubCat ]ProductName BagWeight"}
     *
     * @param productBagMapping The product bag mapping entity
     * @return Formatted product name string
     */
    public String buildProductName(ProductBagMapping productBagMapping) {
        return productHelper.buildSkuLanguageAware(productBagMapping);
    }

    /**
     * Builds a product name string with localized weight suffix
     *
     * @param productBagMapping The product bag mapping entity
     * @return Formatted product name string with localized weight
     */
    public String buildProductNameWithLocalizedWeight(ProductBagMapping productBagMapping) {
        return productHelper.buildSkuLanguageAware(productBagMapping);
    }

    /**
     * Formats a time range string from TimeFormat
     *
     * @param timeFormat The time format entity
     * @param formatter  The DateTimeFormatter to use
     * @return Formatted time range string (e.g., "07:00 AM - 08:00 AM")
     */
    public String formatTimeRange(TimeFormat timeFormat, DateTimeFormatter formatter) {
        return timeFormat.getFromHour().format(formatter) + " - " + timeFormat.getToHour().format(formatter);
    }

    /**
     * Gets production lines based on request context
     *
     * @param isBackendRequest Flag indicating if request is from backend
     * @param millId           The mill ID for backend requests
     * @param chakkiRequest    Optional flag for chakki line filtering
     * @return List of production lines
     */
    public List<ProductionLine> getProductionLines(boolean isBackendRequest, Long millId, Boolean chakkiRequest) {
        if (isBackendRequest) {
            return Objects.nonNull(chakkiRequest)
                    ? productionLineRepo.findAllByMillIdAndChakkiLineAndDeletedFalse(millId, chakkiRequest)
                    : productionLineRepo.findAllByMillIdAndDeletedFalse(millId);
        } else {
            List<Long> userMills = userAuthProvider.getUserDetails().getMills();
            return Objects.nonNull(chakkiRequest)
                    ? productionLineRepo.findAllByMillIdInAndChakkiLineAndDeletedFalse(userMills, chakkiRequest)
                    : productionLineRepo.findAllByMillIdInAndDeletedFalse(userMills);
        }
    }

    /**
     * Gets mill IDs based on request context
     *
     * @param isBackendRequest Flag indicating if request is from backend
     * @param millId           The mill ID for backend requests
     * @return List of mill IDs
     */
    public List<Long> getMillIds(boolean isBackendRequest, Long millId) {
        return isBackendRequest ? List.of(millId) : userAuthProvider.getUserDetails().getMills();
    }

    /**
     * Builds an empty production table with default values
     *
     * @param shiftId     The shift ID
     * @param referenceId The reference ID
     * @return Empty ProductionTableDTO with default values
     */
    public ProductionTableDTO buildEmptyProductionTable(String shiftId, Long referenceId) {
        return ProductionTableDTO.builder()
                .shiftId(shiftId)
                .referenceId(referenceId)
                .headerInformation(List.of())
                .bodyInformation(List.of())
                .footerInformation(List.of())
                .adjustmentRequest(List.of())
                .smallPacking(List.of())
                .shootingReport(null)
                .build();
    }

    /**
     * Builds header information for the production table
     *
     * @param productBagMappings List of product bag mappings
     * @param productionLines    List of production lines
     * @param useLocalizedWeight Whether to use localized weight suffix
     * @return List of HeaderInformation
     */
    public List<HeaderInformation> buildHeaderInformation(List<ProductBagMapping> productBagMappings,
                                                          List<ProductionLine> productionLines,
                                                          boolean useLocalizedWeight) {
        List<HeaderInformation> headerInformation = new ArrayList<>();
        headerInformation.add(HeaderInformation.builder()
                .headerName(massagesUtil.languageProcess("global.hour.name", null))
                .subHeaders(List.of())
                .build());

        productBagMappings.forEach(productBagMapping -> {
            String productName = useLocalizedWeight
                    ? buildProductNameWithLocalizedWeight(productBagMapping)
                    : buildProductName(productBagMapping);
            List<String> subHeaders = productionLines.stream()
                    .map(e -> LanguageDetect.getFieldValue(e, "productionLineName"))
                    .toList();
            headerInformation.add(HeaderInformation.builder()
                    .headerName(productName)
                    .subHeaders(subHeaders.isEmpty() ? List.of(DEFAULT_VALUE) : subHeaders)
                    .build());
        });

        return headerInformation;
    }

    /**
     * Creates footer header with total label
     *
     * @return FooterInformation with total label
     */
    public FooterInformation createTotalFooterHeader() {
        return FooterInformation.builder()
                .footerName(massagesUtil.languageProcess("global.total.name", null))
                .totalAmounts(List.of())
                .build();
    }

    /**
     * Creates footer header with adjustment label
     *
     * @return FooterInformation with adjustment label
     */
    public FooterInformation createAdjustmentFooterHeader() {
        return FooterInformation.builder()
                .footerName(massagesUtil.languageProcess("global.adjustment.name", null))
                .totalAmounts(List.of())
                .build();
    }

    /**
     * Calculates value based on type (kgs, percentage, or quantity).
     * KG weight is derived via {@link SalesSaudaHelper#getWeightInKg} so that
     * {@code noPerUnit} (packets-per-bag) is included in the calculation.
     *
     * @param type               The type of calculation (kgs, PERCENTAGE, or other)
     * @param quantity           The quantity value (in bags)
     * @param productBagMapping  The product bag mapping (supplies bagWeight + noPerUnit)
     * @param totalAmount        The total amount (in KG) for percentage calculation
     * @return Calculated BigDecimal value
     */
    public BigDecimal calculateValueByType(String type, BigDecimal quantity, ProductBagMapping productBagMapping, BigDecimal totalAmount) {
        BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : null;
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit());
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                return BigDecimal.ZERO;
            }
            return salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit())
                    .divide(totalAmount, 3, RoundingMode.DOWN)
                    .multiply(BigDecimal.valueOf(100));
        }
        return quantity;
    }

    /**
     * Calculates adjustment value based on type.
     * KG weight is derived via {@link SalesSaudaHelper#getWeightInKg} so that
     * {@code noPerUnit} (packets-per-bag) is included in the calculation.
     *
     * @param type             The type of calculation
     * @param quantity         The quantity value (in bags)
     * @param productBagMapping The product bag mapping (supplies bagWeight + noPerUnit)
     * @param totalAdjustment  The total adjustment (in KG) for percentage calculation
     * @return Calculated BigDecimal value
     */
    public BigDecimal calculateAdjustmentValue(String type, BigDecimal quantity, ProductBagMapping productBagMapping, BigDecimal totalAdjustment) {
        BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : null;
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit());
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            if (totalAdjustment.compareTo(BigDecimal.ZERO) == 0) {
                return quantity;
            }
            return salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit())
                    .divide(totalAdjustment, 3, RoundingMode.DOWN)
                    .multiply(BigDecimal.valueOf(100));
        }
        return quantity;
    }

    /**
     * Formats report value based on type
     *
     * @param quantity            The quantity value
     * @param type                The type of formatting
     * @param productBagMapping   The product bag mapping
     * @param totalAmountSupplier Supplier for total amount (for percentage calculation)
     * @return Formatted string value
     */
    public String formatReportValue(BigDecimal quantity, String type, ProductBagMapping productBagMapping,
                                    java.util.function.Supplier<BigDecimal> totalAmountSupplier) {
        if (quantity == null) {
            return DEFAULT_VALUE;
        }
        BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : null;
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return String.valueOf(salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit()));
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            BigDecimal totalAmount = totalAmountSupplier.get();
            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                return "0";
            }
            return String.valueOf(salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit())
                    .divide(totalAmount, 3, RoundingMode.DOWN)
                    .multiply(BigDecimal.valueOf(100)));
        }
        return String.valueOf(quantity.toBigInteger());
    }

    /**
     * Formats report value with BigDecimalFormat
     *
     * @param quantity            The quantity value
     * @param type                The type of formatting
     * @param productBagMapping   The product bag mapping
     * @param totalAmountSupplier Supplier for total amount (for percentage calculation)
     * @return Formatted string value using BigDecimalFormat
     */
    public String formatReportValueWithFormat(BigDecimal quantity, String type, ProductBagMapping productBagMapping,
                                              java.util.function.Supplier<BigDecimal> totalAmountSupplier) {
        if (quantity == null) {
            return DEFAULT_VALUE;
        }
        BigDecimal bw = productBagMapping.getBagWeight() != null ? BigDecimal.valueOf(productBagMapping.getBagWeight()) : null;
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return String.valueOf(com.upheadmanagment.millmitra.serializer.BigDecimalFormat.format(
                    salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit())));
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            BigDecimal totalAmount = totalAmountSupplier.get();
            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                return String.valueOf(com.upheadmanagment.millmitra.serializer.BigDecimalFormat.format(quantity));
            }
            return String.valueOf(com.upheadmanagment.millmitra.serializer.BigDecimalFormat.format(
                    salesSaudaHelper.getWeightInKg(quantity, bw, productBagMapping.getNoPerUnit())
                            .divide(totalAmount, 3, RoundingMode.DOWN)
                            .multiply(BigDecimal.valueOf(100))));
        }
        return String.valueOf(quantity.toBigInteger());
    }

    /**
     * Checks if type is KGS
     *
     * @param type The type string
     * @return true if type is kgs
     */
    public boolean isTypeKgs(String type) {
        return type.equalsIgnoreCase(TYPE_KGS);
    }

    /**
     * Checks if type is PERCENTAGE
     *
     * @param type The type string
     * @return true if type is percentage
     */
    public boolean isTypePercentage(String type) {
        return type.equalsIgnoreCase(TYPE_PERCENTAGE);
    }

    /**
     * Creates a DateTimeFormatter with the standard display format
     *
     * @return DateTimeFormatter with "hh:mm a" pattern
     */
    public DateTimeFormatter getDisplayFormatter() {
        return DateTimeFormatter.ofPattern(DISPLAY_FORMAT);
    }

// ==================== GLOBAL METHODS FOR EXTRA FIELDS (Shift Independent) ====================

    /**
     * Builds adjustment footer rows for a shift.
     * totalAdjustment must already be scoped to the relevant product list.
     */
    public List<FooterInformation> buildAdjustmentInformation(List<ProductBagMapping> productBagMappings,
                                                              List<ProductionLine> productionLines, String shiftId,
                                                              String type, BigDecimal totalAdjustment) {
        List<FooterInformation> adjustmentInfo = new ArrayList<>();
        adjustmentInfo.add(createAdjustmentFooterHeader());

        productBagMappings.forEach(productBagMapping -> {
            List<BigDecimal> total = new ArrayList<>();
            List<Long> productionLineList = new ArrayList<>();

            productionLines.forEach(productionLine -> {
                productionLineList.add(productionLine.getId());
                Adjustment adjustment = adjustmentRepo
                        .findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine)
                        .orElse(Adjustment.builder().quantity(BigDecimal.ZERO).build());
                total.add(calculateAdjustmentValue(type, adjustment.getQuantity(),
                        productBagMapping, totalAdjustment));
            });

            adjustmentInfo.add(FooterInformation.builder()
                    .productId(productBagMapping.getId())
                    .productionLines(productionLineList)
                    .footerName(buildProductNameWithLocalizedWeight(productBagMapping))
                    .totalAmounts(total.isEmpty() ? List.of(BigDecimal.ZERO) : total)
                    .build());
        });

        return adjustmentInfo;
    }

    /**
     * Gets global adjustment information for a shift ID.
     * totalAdjustment is scoped to the provided productBagMappings so that footer rows
     * and percentage values match the table header products.
     */
    public List<FooterInformation> getGlobalAdjustmentInformation(String shiftId, String type,
                                                                  List<ProductBagMapping> productBagMappings,
                                                                  List<ProductionLine> productionLines) {
        Set<Long> productIds = productBagMappings.stream()
                .map(ProductBagMapping::getId)
                .collect(Collectors.toSet());
        BigDecimal totalAdjustment = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .filter(a -> a.getProduct() != null && productIds.contains(a.getProduct().getId()) && a.getQuantity() != null)
                .map(a -> {
                    BigDecimal bgBD = a.getProduct().getBagWeight() != null ? BigDecimal.valueOf(a.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(a.getQuantity(), bgBD, a.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return buildAdjustmentInformation(productBagMappings, productionLines, shiftId, type, totalAdjustment);
    }

    /**
     * Gets global adjustment request filtered to only products present in the table header.
     */
    public List<AdjustmentReport> getGlobalAdjustmentRequest(String shiftId, LocalDateTime localDateTime,
                                                             List<ProductBagMapping> productBagMappings) {
        Set<Long> productIds = productBagMappings.stream()
                .map(ProductBagMapping::getId)
                .collect(Collectors.toSet());
        List<Adjustment> adjustmentList = adjustmentRepo.findAllByShiftIdAndCreatedAtBetween(
                        shiftId,
                        localDateTime.toLocalDate().atStartOfDay(),
                        localDateTime.toLocalDate().atTime(23, 59, 59))
                .stream()
                .filter(a -> productIds.contains(a.getProduct().getId()))
                .toList();
        return productionService.mapFromAdjustmentReport(adjustmentList);
    }

    /**
     * Gets global shooting report for a shift ID with mill IDs.
     * <p>
     * When {@code feature.shooting.shift_wise_report.enabled} is {@code true} there may be up to
     * 2 shooting records in the DB for the same {@code shiftId} (one per sub-shift: DAY_SHIFT /
     * NIGHT_SHIFT). All matching records are fetched and returned as a {@code List<ShootingDTO>}
     * so that the {@code shootingReport} JSON key always carries an array on the client side.
     * When the feature is {@code false} the value is a single {@code ShootingDTO} or {@code null},
     * preserving the existing whole-day-report behaviour.
     * <p>
     * In both cases the DTO is enriched with {@code consumptionFrom}, {@code consumptionTo},
     * and {@code shiftName} from the corresponding {@link ShiftIdLog} / {@link ShiftProperties}.
     */
    @SneakyThrows
    public Object getGlobalShootingReportWithMills(String shiftId, List<Long> millIds) {
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millIds, List.of()));

        // Fetch the ShiftIdLog once so we can enrich consumptionFrom/To and shiftName
        ShiftIdLog shiftIdLog = shiftIdLogRepo.findByShiftIdAndDeletedFalse(shiftId).orElse(null);
        List<ShiftProperties> configuredShifts = featureSource.isEnabled(FEATURE_SHIFT_WISE_REPORT)
                ? shiftPropertiesRepo.findAllByDeletedFalse()
                : List.of();

        if (featureSource.isEnabled(FEATURE_SHIFT_WISE_REPORT)) {
            return shootingRepo.findAllByShiftIdAndAssociatedMillIds(shiftId, millJson)
                    .stream()
                    .map(shooting -> enrichShootingDTO(shootingService.mapFromShootingReport(shooting), shiftIdLog, configuredShifts))
                    .collect(Collectors.toList());
        }
        return shootingRepo.findByShiftIdAndAssociatedMillIds(shiftId, millJson)
                .map(shooting -> enrichShootingDTO(shootingService.mapFromShootingReport(shooting), shiftIdLog, configuredShifts))
                .orElse(null);
    }

    /**
     * Enriches a {@link ShootingDTO} with consumption window and shift name derived from
     * the {@link ShiftIdLog} and configured {@link ShiftProperties}.
     */
    private ShootingDTO enrichShootingDTO(ShootingDTO dto, ShiftIdLog shiftIdLog,
                                          List<ShiftProperties> configuredShifts) {
        if (shiftIdLog == null) return dto;
        dto.setConsumptionFrom(shiftIdLog.getStartTime());
        dto.setConsumptionTo(shiftIdLog.getEndTime());
        if (!configuredShifts.isEmpty()) {
            Shift mappedShift = resolveShiftFromShiftIdLog(shiftIdLog, configuredShifts);
            dto.setShiftName(mappedShift != null ? mappedShift.name() : null);
        }
        return dto;
    }

    /**
     * Resolves the {@link Shift} for a given {@link ShiftIdLog} by matching its start time
     * against the configured shift windows.
     */
    private Shift resolveShiftFromShiftIdLog(ShiftIdLog shiftIdLog, List<ShiftProperties> configuredShifts) {
        LocalDateTime startTime = shiftIdLog.getStartTime();
        if (startTime == null) return null;
        return configuredShifts.stream()
                .filter(sp -> isTimeInShiftWindow(startTime.toLocalTime(), sp.getFromHour(), sp.getToHour()))
                .map(ShiftProperties::getShift)
                .findFirst()
                .orElse(null);
    }

    /**
     * Returns {@code true} when {@code reportTime} falls within the shift window
     * [{@code fromHour}, {@code toHour}). Handles overnight (cross-midnight) shifts.
     */
    private boolean isTimeInShiftWindow(LocalTime reportTime, LocalTime fromHour, LocalTime toHour) {
        if (reportTime == null || fromHour == null || toHour == null) return false;
        if (fromHour.equals(toHour)) return true;
        if (fromHour.isBefore(toHour)) {
            return !reportTime.isBefore(fromHour) && reportTime.isBefore(toHour);
        }
        // Overnight shift: fromHour > toHour
        return !reportTime.isBefore(fromHour) || reportTime.isBefore(toHour);
    }

    /**
     * Gets global reprocessing data for a shift ID.
     */
    public ReprocessingDTO getGlobalReprocessing(String shiftId) {
        return reprocessingRepo.findByShiftId(shiftId)
                .map(reprocessing -> modelMapper.map(reprocessing, ReprocessingDTO.class))
                .orElse(null);
    }

    /**
     * Gets quality check information for a shift/reference scoped to current header products.
     *
     * This enables product-wise QC cards in production tables while preserving old behavior
     * through feature gating inside ProductionQualityCheckService.
     */
    public List<ElementTemplateDTO> getGlobalQualityCheckInformation(Long referenceId, String shiftId,
                                                                     List<ProductBagMapping> productBagMappings) {
        List<Long> productBagMappingIds = productBagMappings.stream()
                .map(ProductBagMapping::getId)
                .toList();
        return productionQualityCheckService.getQCReportByReferenceId(referenceId, shiftId, productBagMappingIds);
    }

    /**
     * Populates all global extra fields in the ProductionTableDTO.
     * These fields return the same data regardless of shift type (NightShift, DayShift, AllDay).
     */
    public void populateGlobalExtraFields(ProductionTableDTO tableDTO, String shiftId, Long referenceId,
                                          LocalDateTime localDateTime, String type,
                                          List<ProductBagMapping> productBagMappings,
                                          List<ProductionLine> productionLines, List<Long> millIds) {
        tableDTO.setAdjustmentInformation(getGlobalAdjustmentInformation(shiftId, type, productBagMappings, productionLines));
        tableDTO.setAdjustmentRequest(getGlobalAdjustmentRequest(shiftId, localDateTime, productBagMappings));
        tableDTO.setShootingReport(getGlobalShootingReportWithMills(shiftId, millIds));
        tableDTO.setReprocessing(getGlobalReprocessing(shiftId));
        tableDTO.setQualityCheckInformation(getGlobalQualityCheckInformation(referenceId, shiftId, productBagMappings));
    }

    /**
     * Populates downtime information in the ProductionTableDTO.
     */
    public void populateDownTimeInformation(ProductionTableDTO tableDTO, List<TimeFormat> timeFormats,
                                            String shiftId, List<Long> millIds) {
        tableDTO.setDownTimeInformation(collectDownTimeInformation(timeFormats, shiftId, millIds));
    }

    /**
     * Builds the adjustment body row (ShiftReportDTO) for inclusion in the production table body.
     * Used in total report views to show per-product adjustments as a body row alongside
     * Day Shift and Night Shift rows.
     *
     * @param shiftId            The shift ID
     * @param type               The type of report (kgs, PERCENTAGE, quantity)
     * @param productBagMappings List of product bag mappings (must match header products)
     * @param productionLines    List of production lines
     * @param useLocalizedWeight Whether to use localized weight suffix in product names
     * @return ShiftReportDTO representing the adjustment body row
     */
    public ShiftReportDTO buildAdjustmentBodyRow(String shiftId, String type,
                                                 List<ProductBagMapping> productBagMappings,
                                                 List<ProductionLine> productionLines,
                                                 boolean useLocalizedWeight) {
        Set<Long> productIds = productBagMappings.stream()
                .map(ProductBagMapping::getId)
                .collect(Collectors.toSet());

        BigDecimal totalAdjustment = adjustmentRepo.findAllByShiftIdAndDeletedFalse(shiftId).stream()
                .filter(a -> productIds.contains(a.getProduct().getId()))
                .filter(a -> Objects.nonNull(a.getQuantity()))
                .map(a -> {
                    BigDecimal bgBD = a.getProduct().getBagWeight() != null ? BigDecimal.valueOf(a.getProduct().getBagWeight()) : null;
                    return salesSaudaHelper.getWeightInKg(a.getQuantity(), bgBD, a.getProduct().getNoPerUnit());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        ShiftReportDTO adjustmentBodyRow = new ShiftReportDTO();
        adjustmentBodyRow.setFirstColumnInfo(massagesUtil.languageProcess("global.adjustment.name", null));

        List<ProductDetailsDTO> productDetails = new ArrayList<>();
        productBagMappings.forEach(productBagMapping -> {
            List<String> adjustmentInfo = new ArrayList<>();
            productionLines.forEach(productionLine -> {
                Adjustment adjustment = adjustmentRepo
                        .findByShiftIdAndProductAndProductionLineAndDeletedFalse(shiftId, productBagMapping, productionLine)
                        .orElse(Adjustment.builder().quantity(BigDecimal.ZERO).build());
                adjustmentInfo.add(String.valueOf(calculateAdjustmentValue(
                        type, adjustment.getQuantity(), productBagMapping, totalAdjustment)));
            });
            productDetails.add(ProductDetailsDTO.builder()
                    .products(useLocalizedWeight
                            ? buildProductNameWithLocalizedWeight(productBagMapping)
                            : buildProductName(productBagMapping))
                    .totalWeight(adjustmentInfo.isEmpty() ? List.of(DEFAULT_VALUE) : adjustmentInfo)
                    .build());
        });

        adjustmentBodyRow.setProductDetails(productDetails);
        return adjustmentBodyRow;
    }

    /**
     * Aligns a single shift body row's products to match the total-table header order.
     * Products missing from the shift row receive placeholder values so every column aligns.
     *
     * @param shiftInfo         The shift body row to align
     * @param totalTableHeaders Full header list from the total table (including "Hour" column)
     * @return A new ShiftReportDTO with products ordered and padded to match the header
     */
    public ShiftReportDTO alignShiftToHeader(ShiftReportDTO shiftInfo,
                                             List<HeaderInformation> totalTableHeaders) {
        // Skip "Hour" column — build ordered name list and lookup map in one pass
        List<String> headerProductOrder = totalTableHeaders.stream()
                .map(HeaderInformation::getHeaderName)
                .skip(1)
                .toList();
        Map<String, HeaderInformation> headerMap = totalTableHeaders.stream()
                .skip(1)
                .collect(Collectors.toMap(HeaderInformation::getHeaderName, h -> h, (a, b) -> a));

        ShiftReportDTO aligned = new ShiftReportDTO();
        aligned.setFirstColumnInfo(shiftInfo.getFirstColumnInfo());
        aligned.setTimeFormat(shiftInfo.getTimeFormat());

        Map<String, ProductDetailsDTO> productMap = shiftInfo.getProductDetails().stream()
                .collect(Collectors.toMap(ProductDetailsDTO::getProducts, p -> p, (p1, p2) -> p1));

        List<ProductDetailsDTO> alignedProducts = headerProductOrder.stream()
                .map(productName -> {
                    ProductDetailsDTO existing = productMap.get(productName);
                    if (existing != null) return existing;
                    HeaderInformation header = headerMap.get(productName);
                    List<String> placeholders = (header != null
                            && header.getSubHeaders() != null
                            && !header.getSubHeaders().isEmpty())
                            ? header.getSubHeaders().stream()
                            .map(s -> DEFAULT_VALUE)
                            .collect(Collectors.toList())
                            : List.of(DEFAULT_VALUE);
                    return ProductDetailsDTO.builder()
                            .products(productName)
                            .totalWeight(placeholders)
                            .build();
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        aligned.setProductDetails(alignedProducts);
        return aligned;
    }

    /**
     * Collects downtime information for the given time formats and shift ID.
     */
    @SneakyThrows
    public List<DownTimeInformation> collectDownTimeInformation(List<TimeFormat> timeFormats,
                                                                String shiftId, List<Long> millIds) {
        List<Long> timeFormatIds = timeFormats.stream().map(TimeFormat::getId).toList();
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(millIds, List.of()));
        DateTimeFormatter formatter = getDisplayFormatter();
        return shiftReportRepo.findAllByTimeFormatInAndShiftIdAndMillIdAndDeletedFalse(timeFormatIds, shiftId, millJson)
                .stream()
                .filter(e -> StringUtils.hasLength(e.getRemarks()))
                .map(e -> new DownTimeInformation(
                        formatTimeRange(e.getTimeFormat(), formatter),
                        modelMapper.map(e.getTimeFormat(), TimeFormatDTO.class),
                        e.getRemarks()
                ))
                .toList();
    }
}
