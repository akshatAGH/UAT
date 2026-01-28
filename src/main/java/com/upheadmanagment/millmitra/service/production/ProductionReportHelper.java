/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.upheadmanagment.millmitra.dto.request_response.production.FooterInformation;
import com.upheadmanagment.millmitra.dto.request_response.production.HeaderInformation;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionTableDTO;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.settings.production.TimeFormat;
import com.upheadmanagment.millmitra.repository.production.ProductionLineRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
    public static final String BAG_WEIGHT_SUFFIX = "kg";
    public static final String DEFAULT_VALUE = "--";
    public static final String TYPE_KGS = "kgs";
    public static final String TYPE_PERCENTAGE = "PERCENTAGE";

    @Autowired
    private ProductionLineRepo productionLineRepo;

    @Autowired
    private UserAuthProvider userAuthProvider;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Builds a product name string from ProductBagMapping
     *
     * @param productBagMapping The product bag mapping entity
     * @return Formatted product name string (e.g., "Product Name 25kg")
     */
    public String buildProductName(ProductBagMapping productBagMapping) {
        return LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName")
                + " " + productBagMapping.getBagWeight() + BAG_WEIGHT_SUFFIX;
    }

    /**
     * Builds a product name string with localized weight suffix
     *
     * @param productBagMapping The product bag mapping entity
     * @return Formatted product name string with localized weight
     */
    public String buildProductNameWithLocalizedWeight(ProductBagMapping productBagMapping) {
        return LanguageDetect.getFieldValue(productBagMapping.getProduct(), "productName")
                + " " + productBagMapping.getBagWeight()
                + massagesUtil.languageProcess("global.weight.name", null);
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
     * Calculates value based on type (kgs, percentage, or quantity)
     *
     * @param type        The type of calculation (kgs, PERCENTAGE, or other)
     * @param quantity    The quantity value
     * @param bagWeight   The bag weight
     * @param totalAmount The total amount for percentage calculation
     * @return Calculated BigDecimal value
     */
    public BigDecimal calculateValueByType(String type, BigDecimal quantity, Double bagWeight, BigDecimal totalAmount) {
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return quantity.multiply(BigDecimal.valueOf(bagWeight));
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                return BigDecimal.ZERO;
            }
            return quantity.multiply(BigDecimal.valueOf(bagWeight))
                    .divide(totalAmount, 3, RoundingMode.DOWN)
                    .multiply(BigDecimal.valueOf(100));
        }
        return quantity;
    }

    /**
     * Calculates adjustment value based on type
     *
     * @param type            The type of calculation
     * @param quantity        The quantity value
     * @param bagWeight       The bag weight
     * @param totalAdjustment The total adjustment for percentage calculation
     * @return Calculated BigDecimal value
     */
    public BigDecimal calculateAdjustmentValue(String type, BigDecimal quantity, Double bagWeight, BigDecimal totalAdjustment) {
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return quantity.multiply(BigDecimal.valueOf(bagWeight));
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            if (totalAdjustment.compareTo(BigDecimal.ZERO) == 0) {
                return quantity;
            }
            return quantity.multiply(BigDecimal.valueOf(bagWeight))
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
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return String.valueOf(quantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight())));
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            BigDecimal totalAmount = totalAmountSupplier.get();
            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                return "0";
            }
            return String.valueOf(quantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))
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
        if (type.equalsIgnoreCase(TYPE_KGS)) {
            return String.valueOf(com.upheadmanagment.millmitra.serializer.BigDecimalFormat.format(
                    quantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))));
        } else if (type.equalsIgnoreCase(TYPE_PERCENTAGE)) {
            BigDecimal totalAmount = totalAmountSupplier.get();
            if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                return String.valueOf(com.upheadmanagment.millmitra.serializer.BigDecimalFormat.format(quantity));
            }
            return String.valueOf(com.upheadmanagment.millmitra.serializer.BigDecimalFormat.format(
                    quantity.multiply(BigDecimal.valueOf(productBagMapping.getBagWeight()))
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
}
