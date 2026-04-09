/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils.sauda.sales;

import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.global.Language;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * ProductHelper – central utility for building product SKU / display-name strings.
 * <p>
 * All inline SKU-construction expressions that previously were scattered across service
 * classes are consolidated here, so any format change only needs to happen in one place.
 *
 * <pre>
 * Pattern overview
 * ─────────────────────────────────────────────────────────────────────────────
 * buildSku(entity)                    → "Product 25 kg"  (BigDecimalFormat, request-locale label)
 * buildSkuHindi(entity)               → "उत्पाद 25 किलोग्राम" (BigDecimalFormat, fixed Hindi label)
 * buildSkuLanguageAware(entity)       → "Product 25kg"   (LanguageDetect, raw wt, NO space before label)
 * buildSkuLanguageAwareSpaced(entity) → "Product 25 kg"  (LanguageDetect, raw wt, space before label)
 * buildSkuHindiRaw(entity)            → "उत्पाद 25 किलोग्राम" (raw Hindi field, raw wt, space, fixed locale)
 * </pre>
 *
 * @author SUNIT MAL
 * @since 09-04-26
 */
@Component
public class ProductHelper {

    private static final String WEIGHT_KEY = "global.weight.name";

    @Autowired
    private MassagesUtil massagesUtil;

    @Autowired
    private MessageSource messageSource;

    // ──────────────────────────────────────────────────────────────────────────
    // BigDecimalFormat-based SKUs  (strips trailing zeros from bag weight)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Builds a request-locale product SKU with {@link BigDecimalFormat} formatting.
     * Result: {@code "ProductName 25 kg"}
     *
     * <p>Used in {@code BaseService.mapFromProductBagMapping()},
     * {@code mapFromProductBagMappingLite()}, {@code ProductionService}, and {@code OrderService}.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted SKU string
     */
    public String buildSku(ProductBagMapping entity) {
        return entity.getProduct().getProductName()
                + " " + BigDecimalFormat.format(entity.getBagWeight() != null ? BigDecimal.valueOf(entity.getBagWeight()) : BigDecimal.ZERO)
                + " " + massagesUtil.languageProcess(WEIGHT_KEY, null);
    }

    /**
     * Builds a fixed-Hindi-locale product SKU with {@link BigDecimalFormat} formatting.
     * Falls back to the English name when the Hindi name is {@code null}.
     * Result: {@code "उत्पाद 25 किलोग्राम"}
     *
     * <p>Used in {@code BaseService.mapFromProductBagMapping()} and
     * {@code mapFromProductBagMappingLite()}.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted Hindi SKU string
     */
    public String buildSkuHindi(ProductBagMapping entity) {
        String name = Objects.requireNonNullElse(entity.getProduct().getProductNameHindi(), entity.getProduct().getProductName());
        return name
                + " " + BigDecimalFormat.format(entity.getBagWeight() != null ? BigDecimal.valueOf(entity.getBagWeight()) : BigDecimal.ZERO)
                + " " + massagesUtil.languageProcessByModel(WEIGHT_KEY, Language.HINDI);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // LanguageDetect-based SKUs  (raw bag weight, no BigDecimalFormat)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Builds a language-aware product name using {@link LanguageDetect}.
     * The weight label is appended <em>without</em> a leading space.
     * Result: {@code "Product 25kg"}
     *
     * <p>Used in {@code ProductionReportHelper.buildProductNameWithLocalizedWeight()},
     * production shift reports, and adjustment reports.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted product name string
     */
    public String buildSkuLanguageAware(ProductBagMapping entity) {
        return LanguageDetect.getFieldValue(entity.getProduct(), "productName")
                + " " + entity.getBagWeight()
                + massagesUtil.languageProcess(WEIGHT_KEY, null);
    }

    /**
     * Builds a language-aware product name using {@link LanguageDetect}.
     * The weight label is appended <em>with</em> a leading space.
     * Result: {@code "Product 25 kg"}
     *
     * <p>Used in {@code ExMillPriceBookService}, {@code AdditionalExpensesService},
     * and {@code AdjustmentService.getAdjustmentFieldInformation()}.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted product name string
     */
    public String buildSkuLanguageAwareSpaced(ProductBagMapping entity) {
        return LanguageDetect.getFieldValue(entity.getProduct(), "productName")
                + " " + entity.getBagWeight()
                + " " + massagesUtil.languageProcess(WEIGHT_KEY, null);
    }

    /**
     * Builds a fixed-Hindi product name using the raw Hindi field (bypasses {@link LanguageDetect}).
     * The weight label is appended with a leading space using the fixed Hindi locale.
     * Result: {@code "उत्पाद 25 किलोग्राम"}
     *
     * <p>Used alongside {@link #buildSkuLanguageAwareSpaced} in {@code ExMillPriceBookService}
     * and {@code AdditionalExpensesService} where an explicit Hindi column is required.
     *
     * @param entity the {@link ProductBagMapping} entity
     * @return formatted Hindi product name string
     */
    public String buildSkuHindiRaw(ProductBagMapping entity) {
        return Objects.requireNonNullElse(entity.getProduct().getProductNameHindi(), "")
                + " " + entity.getBagWeight()
                + " " + messageSource.getMessage(WEIGHT_KEY, null, Language.HINDI.getLocale());
    }
}
