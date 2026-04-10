/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils.sauda.sales;

import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * ProductHelper – central utility for building product SKU / display-name strings.
 * <p>
 * SKU pattern: {@code "[SubCategory ]ProductName BagWeight"}
 * <ul>
 *   <li>{@code subCategoriseName} is prepended when non-blank.</li>
 *   <li>No weight-unit label is appended.</li>
 * </ul>
 *
 * <pre>
 * Pattern overview
 * ─────────────────────────────────────────────────────────────────────────────
 * buildSku(entity)                    → "SubCat Product 25"   (BigDecimalFormat on weight)
 * buildSkuHindi(entity)               → "SubCat उत्पाद 25"    (BigDecimalFormat on weight)
 * buildSkuLanguageAware(entity)       → "SubCat Product 25"   (LanguageDetect, raw weight)
 * buildSkuLanguageAwareSpaced(entity) → "SubCat Product 25"   (LanguageDetect, raw weight)
 * buildSkuHindiRaw(entity)            → "SubCat उत्पाद 25"    (raw Hindi field, raw weight)
 * </pre>
 *
 * @author SUNIT MAL
 * @since 09-04-26
 */
@Component
public class ProductHelper {

    // ──────────────────────────────────────────────────────────────────────────
    // BigDecimalFormat-based SKUs  (strips trailing zeros from bag weight)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Builds a request-locale product SKU with {@link BigDecimalFormat} formatting.
     * Result: {@code "[SubCat ]ProductName 25 kg"}
     *
     * <p>Used in {@code BaseService.mapFromProductBagMapping()},
     * {@code mapFromProductBagMappingLite()}, {@code ProductionService}, and {@code OrderService}.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted SKU string
     */
    public String buildSku(ProductBagMapping entity) {
        return subCategoryPrefix(entity)
                + entity.getProduct().getProductName()
                + weightSuffix(entity.getBagWeight());
    }

    /**
     * Builds a fixed-Hindi-locale product SKU with {@link BigDecimalFormat} formatting.
     * Falls back to the English name when the Hindi name is {@code null}.
     * Result: {@code "[SubCat ]उत्पाद 25 kg"}
     *
     * <p>Used in {@code BaseService.mapFromProductBagMapping()} and
     * {@code mapFromProductBagMappingLite()}.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted Hindi SKU string
     */
    public String buildSkuHindi(ProductBagMapping entity) {
        String name = Objects.requireNonNullElse(entity.getProduct().getProductNameHindi(), entity.getProduct().getProductName());
        return subCategoryPrefix(entity)
                + name
                + weightSuffix(entity.getBagWeight());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // LanguageDetect-based SKUs  (raw bag weight, no BigDecimalFormat)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Builds a language-aware product name using {@link LanguageDetect}.
     * Result: {@code "[SubCat ]Product 25 kg"}
     *
     * <p>Used in {@code ProductionReportHelper.buildProductNameWithLocalizedWeight()},
     * production shift reports, and adjustment reports.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted product name string
     */
    public String buildSkuLanguageAware(ProductBagMapping entity) {
        return subCategoryPrefix(entity)
                + LanguageDetect.getFieldValue(entity.getProduct(), "productName")
                + weightSuffix(entity.getBagWeight());
    }

    /**
     * Builds a language-aware product name using {@link LanguageDetect}.
     * Result: {@code "[SubCat ]Product 25 kg"}
     *
     * <p>Used in {@code ExMillPriceBookService}, {@code AdditionalExpensesService},
     * and {@code AdjustmentService.getAdjustmentFieldInformation()}.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted product name string
     */
    public String buildSkuLanguageAwareSpaced(ProductBagMapping entity) {
        return subCategoryPrefix(entity)
                + LanguageDetect.getFieldValue(entity.getProduct(), "productName")
                + weightSuffix(entity.getBagWeight());
    }

    /**
     * Builds a fixed-Hindi product name using the raw Hindi field.
     * Result: {@code "[SubCat ]उत्पाद 25 kg"}
     *
     * <p>Used alongside {@link #buildSkuLanguageAwareSpaced} in {@code ExMillPriceBookService}
     * and {@code AdditionalExpensesService} where an explicit Hindi column is required.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted Hindi product name string
     */
    public String buildSkuHindiRaw(ProductBagMapping entity) {
        return subCategoryPrefix(entity)
                + Objects.requireNonNullElse(entity.getProduct().getProductNameHindi(), "")
                + weightSuffix(entity.getBagWeight());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Internal helpers
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Returns {@code " 25 kg"} when {@code bagWeight} is non-null, otherwise {@code ""}.
     * Ensures loose products (bagWeight = null) do not get a spurious "0 kg" or "null kg" suffix.
     */
    private String weightSuffix(Double bagWeight) {
        if (bagWeight == null) return "";
        return " " + BigDecimalFormat.format(BigDecimal.valueOf(bagWeight)) + " kg";
    }

    /**
     * Returns {@code "SubCategoryName "} (with trailing space) when
     * {@link ProductBagMapping#getSubCategoriseName()} is non-blank, otherwise {@code ""}.
     */
    private String subCategoryPrefix(ProductBagMapping entity) {
        String sub = entity.getSubCategoriseName();
        return (sub != null && !sub.isBlank()) ? sub + " " : "";
    }
}
