/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.EditSaudaProductRequest;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.sales.PoNumberParams;
import com.upheadmanagment.millmitra.entity.settings.sales.ProductSaudaIdParams;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.DirectSaudaProductRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.PoNumberParamsRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaIdParamsRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.PurchaseOrderInformationRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * SalesSaudaHelper
 *
 * @author SUNIT MAL
 * @since 22-01-26
 */
@Component
@RequiredArgsConstructor
public class SalesSaudaHelper {
    private final ProductSaudaIdParamsRepo productSaudaIdParamsRepo;
    private final PoNumberParamsRepo poNumberParamsRepo;
    private final ProductSaudaResponseRepo productSaudaResponseRepo;
    private final PurchaseOrderInformationRepo purchaseOrderInformationRepo;
    private final DirectSaudaProductRepo directSaudaProductRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final ExMillPriceRepo exMillPriceRepo;
    private final MassagesUtil massagesUtil;

    @Transactional
    public String generateSaudaId(List<String> saudaIds) {
        List<ProductSaudaIdParams> productSaudaIdParamsRepoAll = productSaudaIdParamsRepo.findAll();
        ProductSaudaIdParams productSaudaIdParams;
        if (productSaudaIdParamsRepoAll.isEmpty()) {
            productSaudaIdParams = ProductSaudaIdParams.builder()
                    .prefix("PS")
                    .suffix(SuffixFiledType.TEXT)
                    .suffixLength(2L)
                    .fieldSeparator(Separator.NONE)
                    .randomValue(SuffixFiledType.NUMBER)
                    .valueLength(4L)
                    .build();
        } else {
            productSaudaIdParams = productSaudaIdParamsRepoAll.get(0);
        }
        String value;
        if (productSaudaIdParams.getRandomValue().equals(SuffixFiledType.NUMBER)) {
            value = String.valueOf((int) (Math.random() * Math.pow(10, productSaudaIdParams.getValueLength())));
        } else if (productSaudaIdParams.getRandomValue().equals(SuffixFiledType.TEXT)) {
            value = generateRandomString(productSaudaIdParams.getValueLength());
        } else if (productSaudaIdParams.getRandomValue().equals(SuffixFiledType.DATE)) {
            value = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (productSaudaIdParams.getRandomValue().equals(SuffixFiledType.DATE_TIME)) {
            value = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else {
            value = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        String suffix;
        if (productSaudaIdParams.getSuffix().equals(SuffixFiledType.DATE_TIME)) {
            suffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else if (productSaudaIdParams.getSuffix().equals(SuffixFiledType.DATE)) {
            suffix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (productSaudaIdParams.getSuffix().equals(SuffixFiledType.NUMBER)) {
            String sequenceValue = nextSequentialNumerical(productSaudaIdParams.getLastSuffixSequence(), productSaudaIdParams.getSuffixLength(), productSaudaIdParams.getUpdatedAt());
            suffix = sequenceValue.substring((int) (sequenceValue.length() + 1 - productSaudaIdParams.getSuffixLength()));
        } else if (productSaudaIdParams.getSuffix().equals(SuffixFiledType.TEXT)) {
            suffix = nextSequentialAlphabetisation(productSaudaIdParams.getLastSuffixSequence(), productSaudaIdParams.getSuffixLength(), productSaudaIdParams.getUpdatedAt());
        } else {
            suffix = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        String saudaId = productSaudaIdParams.getPrefix() + productSaudaIdParams.getFieldSeparator().getValue() + value + productSaudaIdParams.getFieldSeparator().getValue() + suffix;

        if (saudaIds.contains(saudaId)) {
            return generateSaudaId(saudaIds);
        } else {
            productSaudaIdParams.setLastSuffixSequence(suffix);
            productSaudaIdParamsRepo.save(productSaudaIdParams);
            return saudaId;
        }
    }

    /**
     * generatePoNumber - Auto-generates a unique Purchase Order Number with format {@code DDMMYY{sep}{SQ}}.
     * <p>
     * Configuration is read from {@link PoNumberParams} (admin-manageable).
     * Defaults: separator = DASH, sequenceLength = 2.
     * The sequential part resets to 01 at the start of every new day.
     *
     * @param existingPoNumbers list of already-used PO numbers (for uniqueness check)
     * @return generated PO number string
     */
    @Transactional
    public String generatePoNumber(List<String> existingPoNumbers) {
        List<PoNumberParams> all = poNumberParamsRepo.findAllByDeletedFalse();
        PoNumberParams params;
        if (all.isEmpty()) {
            params = PoNumberParams.builder()
                    .fieldSeparator(Separator.DASH)
                    .sequenceLength(2L)
                    .build();
        } else {
            params = all.get(0);
        }

        // Date part: DDMMYY in IST
        String datePart = LocalDate.now(ZoneId.of("Asia/Kolkata"))
                .format(DateTimeFormatter.ofPattern("ddMMyy"));

        // Optional prefix
        String prefix = (params.getPrefix() != null && !params.getPrefix().isBlank())
                ? params.getPrefix() : "";

        // Separator
        Separator sep = params.getFieldSeparator() != null ? params.getFieldSeparator() : Separator.DASH;

        // Sequence (resets daily)
        long seqLen = params.getSequenceLength() != null ? params.getSequenceLength() : 2L;
        String sequence = nextSequentialNumerical(params.getLastSuffixSequence(), seqLen, params.getUpdatedAt() != null ? params.getUpdatedAt() : LocalDateTime.now());
        // Trim to seqLen digits from end
        if (sequence.length() > seqLen) {
            sequence = sequence.substring(sequence.length() - (int) seqLen);
        }

        // Assemble: [prefix]DDMMYY[sep]SQ
        String poNumber = prefix + datePart + sep.getValue() + sequence;

        if (existingPoNumbers.contains(poNumber)) {
            // Temporarily override lastSuffixSequence for recursion-safety
            params.setLastSuffixSequence(sequence);
            poNumberParamsRepo.save(params);
            return generatePoNumber(existingPoNumbers);
        } else {
            params.setLastSuffixSequence(sequence);
            poNumberParamsRepo.save(params);
            return poNumber;
        }
    }

    public String generateRandomString(Long length) {
        String ALPHABETIC_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        SecureRandom RANDOM = new SecureRandom();
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < length; i++) {
            int randomIndex = RANDOM.nextInt(ALPHABETIC_CHARACTERS.length());
            stringBuilder.append(ALPHABETIC_CHARACTERS.charAt(randomIndex));
        }
        return stringBuilder.toString();
    }

    /**
     * nextSequentialNumerical - Generates the next sequential numerical value.
     * Logic: Increments the last sequence or starts from zero if not present.
     *
     * @param lastSuffixSequence The last suffix sequence.
     * @param length             The length of the sequence.
     * @param lastUpdatedAt      The last update timestamp.
     * @return The next sequential numerical value.
     */
    public String nextSequentialNumerical(
            String lastSuffixSequence,
            Long length,
            LocalDateTime lastUpdatedAt
    ) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

        // reset if previous day
        if (lastUpdatedAt == null || !lastUpdatedAt.toLocalDate().isEqual(today)) {
            return String.format("%0" + length + "d", 1);
        }

        long nextValue = StringUtils.hasLength(lastSuffixSequence)
                ? Long.parseLong(lastSuffixSequence) + 1
                : 1;

        return String.format("%0" + length + "d", nextValue);
    }

    /**
     * nextSequentialAlphabetisation - Generates the next sequential alphabetic value.
     * Logic: Increments the last sequence alphabetically or starts from 'A' if not present.
     *
     * @param lastSuffixSequence The last suffix sequence.
     * @param length             The length of the sequence.
     * @param lastUpdatedAt      The last update timestamp.
     * @return The next sequential alphabetic value.
     */
    public String nextSequentialAlphabetisation(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
        if (lastUpdatedAt == null) {
            lastUpdatedAt = LocalDateTime.now();
        }
        if (!lastUpdatedAt.toLocalDate().isEqual(LocalDate.now())) {
            lastSuffixSequence = null;
        }

        if (lastSuffixSequence == null || lastSuffixSequence.isEmpty()) {
            return "A".repeat(Math.toIntExact(length));
        }
        char[] chars = lastSuffixSequence.toCharArray();
        int i = chars.length - 1;
        while (i >= 0) {
            if (chars[i] < 'Z') {
                chars[i]++;
                break;
            } else {
                chars[i] = 'A';
                i--;
            }
        }
        if (i == -1) {
            char[] newChars = new char[chars.length + 1];
            newChars[0] = 'A';
            System.arraycopy(chars, 0, newChars, 1, chars.length);
            chars = newChars;
        }
        String result = new String(chars);
        if (result.length() > length) {
            return result.substring(0, Math.toIntExact(length));
        } else if (result.length() < length) {
            return "A".repeat((int) (length - result.length())) + result;
        }
        return result;
    }

    /**
     * Converts a quantity in Bags to the equivalent weight in Quintals.
     * <p>
     * Formula: {@code Quintals = (Bags × BagWeight × NoPerUnit) / 100}
     * <ul>
     *   <li>BagWeight (KG) – default 1 KG when {@code null} or zero.</li>
     *   <li>NoPerUnit    – number of units per bag; default 1 when {@code null} or zero.</li>
     * </ul>
     *
     * @param value     quantity in Bags
     * @param bagWeight weight of one bag in KG
     * @param noPerUnit number of units per bag
     * @return equivalent weight in Quintals
     */
    public BigDecimal getWeightInQuintal(BigDecimal value, BigDecimal bagWeight, BigDecimal noPerUnit) {
        // 1 Quintal = 100 KG
        BigDecimal bw = (bagWeight == null || bagWeight.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : bagWeight;
        BigDecimal npu = (noPerUnit == null || noPerUnit.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : noPerUnit;
        return Objects.requireNonNullElse(value, BigDecimal.ZERO)
                .multiply(bw)
                .multiply(npu)
                .divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN);
    }

    /**
     * Converts a quantity in Quintals to the equivalent weight in KG.
     *
     * @param value     quantity in Bag
     * @param bagWeight product packet weight
     * @param noPerUnit number of packet present in a bag
     * @return It returns the equivalent weight in KG by multiplying the input value (in bag) with 100.
     * @implNote This method assumes that the input value is already in Quintals and simply converts it to KG by multiplying with 100.
     * @author SUNIT MAL
     * @since 11-04-26
     */
    public BigDecimal getWeightInKg(BigDecimal value, BigDecimal bagWeight, BigDecimal noPerUnit) {
        // 1 Quintal = 100 KG
        BigDecimal bw = (bagWeight == null || bagWeight.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : bagWeight;
        BigDecimal npu = (noPerUnit == null || noPerUnit.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : noPerUnit;
        return Objects.requireNonNullElse(value, BigDecimal.ZERO)
                .multiply(bw)
                .multiply(npu);
    }

    /**
     * Converts a weight in Quintals to the equivalent quantity in Bags.
     * <p>
     * Formula: {@code Bags = (Quintals × 100) / (BagWeight × NoPerUnit)}
     * <ul>
     *   <li>BagWeight (KG) – default 1 KG when {@code null} or zero.</li>
     *   <li>NoPerUnit    – number of units per bag; default 1 when {@code null} or zero.</li>
     * </ul>
     *
     * @param value     quantity in Quintals
     * @param bagWeight weight of one bag in KG
     * @param noPerUnit number of units per bag
     * @return equivalent quantity in Bags
     */
    public BigDecimal getValueInBag(BigDecimal value, BigDecimal bagWeight, BigDecimal noPerUnit) {
        // 1 Quintal = 100 KG
        BigDecimal bw = (bagWeight == null || bagWeight.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : bagWeight;
        BigDecimal npu = (noPerUnit == null || noPerUnit.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : noPerUnit;
        BigDecimal divisor = bw.multiply(npu);
        return Objects.requireNonNullElse(value, BigDecimal.ZERO)
                .multiply(BigDecimal.valueOf(100))
                .divide(divisor, 3, RoundingMode.DOWN);
    }

    /**
     * Converts a price per Bag to the equivalent price per Quintal.
     * <p>
     * Formula: {@code PricePerQuintal = (PricePerBag × 100) / (BagWeight × NoPerUnit)}
     * <ul>
     *   <li>BagWeight (KG) – default 1 KG when {@code null} or zero.</li>
     *   <li>NoPerUnit    – number of units per bag; default 1 when {@code null} or zero.</li>
     * </ul>
     *
     * @param perBagPrice price per bag
     * @param bagWeight   weight of one bag in KG
     * @param noPerUnit   number of units per bag
     * @return equivalent price per Quintal
     */
    public BigDecimal getPricePerQuintal(BigDecimal perBagPrice, BigDecimal bagWeight, BigDecimal noPerUnit) {
        BigDecimal bw = (bagWeight == null || bagWeight.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : bagWeight;
        BigDecimal npu = (noPerUnit == null || noPerUnit.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : noPerUnit;
        BigDecimal divisor = bw.multiply(npu);
        return Objects.requireNonNullElse(perBagPrice, BigDecimal.ZERO)
                .multiply(BigDecimal.valueOf(100))
                .divide(divisor, 5, RoundingMode.CEILING);
    }

    /**
     * Converts a price per Quintal to the equivalent price per Bag.
     * <p>
     * Formula: {@code PricePerBag = (PricePerQuintal × BagWeight × NoPerUnit) / 100}
     * <ul>
     *   <li>BagWeight (KG) – default 1 KG when {@code null} or zero.</li>
     *   <li>NoPerUnit    – number of units per bag; default 1 when {@code null} or zero.</li>
     * </ul>
     *
     * @param perQuintalPrice price per Quintal
     * @param bagWeight       weight of one bag in KG
     * @param noPerUnit       number of units per bag
     * @return equivalent price per Bag
     */
    public BigDecimal getPricePerBag(BigDecimal perQuintalPrice, BigDecimal bagWeight, BigDecimal noPerUnit) {
        BigDecimal bw = (bagWeight == null || bagWeight.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : bagWeight;
        BigDecimal npu = (noPerUnit == null || noPerUnit.compareTo(BigDecimal.ZERO) <= 0) ? BigDecimal.ONE : noPerUnit;
        return Objects.requireNonNullElse(perQuintalPrice, BigDecimal.ZERO)
                .multiply(bw)
                .multiply(npu)
                .divide(BigDecimal.valueOf(100), 5, RoundingMode.HALF_UP);
    }

    // ── Named aliases used across the codebase ─────────────────────────────

    /**
     * Bags → Quintals. Delegates to {@link #getWeightInQuintal}.
     */
    public BigDecimal getQuintalValueFromBag(BigDecimal bags, BigDecimal bagWeight, BigDecimal noPerUnit) {
        return getWeightInQuintal(bags, bagWeight, noPerUnit);
    }

    /**
     * Quintals → Bags. Delegates to {@link #getValueInBag}.
     */
    public BigDecimal getBagValueFromQuintal(BigDecimal quintals, BigDecimal bagWeight, BigDecimal noPerUnit) {
        return getValueInBag(quintals, bagWeight, noPerUnit);
    }

    /**
     * Bag price → Quintal price. Delegates to {@link #getPricePerQuintal}.
     */
    public BigDecimal getQuintalPriceFromBagPrice(BigDecimal bagPrice, BigDecimal bagWeight, BigDecimal noPerUnit) {
        return getPricePerQuintal(bagPrice, bagWeight, noPerUnit);
    }

    /**
     * Quintal price → Bag price. Delegates to {@link #getPricePerBag}.
     */
    public BigDecimal getBagPriceFromQuintalPrice(BigDecimal quintalPrice, BigDecimal bagWeight, BigDecimal noPerUnit) {
        return getPricePerBag(quintalPrice, bagWeight, noPerUnit);
    }

    /**
     * Ensures the sauda is still editable ({@link ProductResponse#SCHEDULED}).
     * Corrections are blocked once the deal is fully dispatched ({@link ProductResponse#DISPATCHED}).
     */

    @SneakyThrows
    public void assertSaudaEditable(PurchaseOrderInformation poi) {
        if (poi == null || poi.getProductSaudaResponseId() == null) {
            return;
        }
        ProductSaudaResponse psr = productSaudaResponseRepo.findById(poi.getProductSaudaResponseId()).orElse(null);
        if (psr == null) {
            return;
        }
        if (!ProductResponse.SCHEDULED.equals(psr.getOfficerStatus())) {
            throw new ExecutionNotAllowException(
                    massagesUtil.languageProcess("SalesSaudaHelper.sauda.edit.notAllowed.message", null));
        }
    }

    public void assertSaudaEditableByPurchaseOrderId(Long purchaseOrderId) {
        if (purchaseOrderId == null) {
            return;
        }
        purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .ifPresent(this::assertSaudaEditable);
    }

    /**
     * Applies {@code scheduledDeliveryDate} on the sauda book and keeps {@code expectedDeliveryDate}
     * aligned to the earliest slot (end-of-day). When only {@code legacyExpectedDeliveryDate} is
     * provided, a single-entry schedule is derived from it.
     */
    public void applyScheduledDeliveryDates(
            PurchaseOrderInformation poi,
            List<LocalDateTime> scheduledDeliveryDate,
            LocalDateTime legacyExpectedDeliveryDate) {

        List<LocalDateTime> effective = resolveScheduledDeliveryDates(scheduledDeliveryDate, legacyExpectedDeliveryDate);
        if (effective.isEmpty()) {
            return;
        }

        List<LocalDateTime> normalized = effective.stream()
                .filter(Objects::nonNull)
                .map(dt -> dt.toLocalDate().atTime(23, 59, 59))
                .sorted()
                .distinct()
                .toList();

        poi.setScheduledDeliveryDate(normalized);
        poi.setExpectedDeliveryDate(normalized.get(0));
    }

    public List<LocalDateTime> resolveScheduledDeliveryDates(
            List<LocalDateTime> scheduledDeliveryDate,
            LocalDateTime legacyExpectedDeliveryDate) {

        if (scheduledDeliveryDate != null && !scheduledDeliveryDate.isEmpty()) {
            return scheduledDeliveryDate.stream().filter(Objects::nonNull).collect(Collectors.toList());
        }
        if (legacyExpectedDeliveryDate != null) {
            return List.of(legacyExpectedDeliveryDate);
        }
        return List.of();
    }

    /**
     * Keeps {@link ProductSaudaResponse} party / logistics fields aligned with the edited sauda book header.
     */
    @Transactional
    public void syncProductSaudaResponseHeader(PurchaseOrderInformation poi) {
        if (poi == null || poi.getProductSaudaResponseId() == null) {
            return;
        }
        productSaudaResponseRepo.findById(poi.getProductSaudaResponseId()).ifPresent(psr -> {
            psr.setBrokerId(poi.getBrokerId());
            psr.setCustomerId(poi.getCustomerId());
            psr.setRegionId(poi.getRegionId());
            psr.setDeliveryType(poi.getDeliveryType());
            psr.setExpectedDeliveryDate(poi.getExpectedDeliveryDate());
            productSaudaResponseRepo.save(psr);
        });
    }

    /**
     * Creates, updates and removes product lines from a single edit request.
     *
     * @param poi                   parent sauda book
     * @param products              lines to create/update; skipped when {@code null} or empty
     * @param removedProductSaudaIds line IDs to soft-delete; skipped when {@code null} or empty
     * @param millIds               mills for default Ex-Mill pricing on new lines
     */
    @Transactional
    public void applyProductListEdits(PurchaseOrderInformation poi, List<EditSaudaProductRequest> products,
                                      List<Long> removedProductSaudaIds, List<Long> millIds)
            throws EntityNotFoundException, InvalidArgumentException {
        List<Long> removalIds = (removedProductSaudaIds != null ? removedProductSaudaIds : Collections.<Long>emptyList()).stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .distinct()
                .toList();
        if ((products == null || products.isEmpty()) && removalIds.isEmpty()) {
            return;
        }
        // Guard against accidental overwrites when a client sends the same item id multiple times.
        // Without this, the later entry silently overwrites the earlier update.
        List<Long> seenIds = new ArrayList<>();
        List<EditSaudaProductRequest> creates = new ArrayList<>();
        List<EditSaudaProductRequest> updates = new ArrayList<>();
        for (EditSaudaProductRequest line : (products != null ? products : Collections.<EditSaudaProductRequest>emptyList())) {
            if (line == null) {
                continue;
            }
            if (isNewProductLine(line)) {
                creates.add(line);
            } else {
                if (seenIds.contains(line.getId())) {
                    throw new InvalidArgumentException(
                            massagesUtil.languageProcess("SalesSaudaHelper.sauda.product.duplicateId.message", null));
                }
                seenIds.add(line.getId());
                updates.add(line);
            }
        }
        if (!removalIds.isEmpty()) {
            List<Long> conflictingIds = updates.stream()
                    .map(EditSaudaProductRequest::getId)
                    .filter(removalIds::contains)
                    .distinct()
                    .toList();
            if (!conflictingIds.isEmpty()) {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("SalesSaudaHelper.sauda.product.editRemoveConflict.message", null));
            }
            applyProductLineRemovals(poi, removalIds);
        }
        for (EditSaudaProductRequest line : creates) {
            createProductLine(poi, line, millIds);
        }
        for (EditSaudaProductRequest line : updates) {
            updateProductLine(poi, line);
        }
    }

    private boolean isNewProductLine(EditSaudaProductRequest line) {
        return line.getId() == null || line.getId() <= 0;
    }

    private void createProductLine(PurchaseOrderInformation poi, EditSaudaProductRequest line, List<Long> millIds)
            throws InvalidArgumentException {
        if (line.getProductId() == null) {
            throw new InvalidArgumentException(
                    massagesUtil.languageProcess("SalesSaudaHelper.sauda.product.productId.required.message", null));
        }

        ProductBagMapping pbm = productBagMappingRepo.findById(line.getProductId()).orElse(null);
        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        BigDecimal valuePerQuintal;
        BigDecimal valuePerBag;
        String type;

        if (line.getQuantityPerBag() != null) {
            valuePerQuintal = getQuintalValueFromBag(line.getQuantityPerBag(), bw, npu);
            valuePerBag = line.getQuantityPerBag();
            type = "BAG";
        } else if (line.getQuantityPerUnit() != null) {
            valuePerQuintal = line.getQuantityPerUnit();
            valuePerBag = getBagValueFromQuintal(line.getQuantityPerUnit(), bw, npu);
            type = "QUINTAL";
        } else {
            valuePerQuintal = null;
            valuePerBag = null;
            type = null;
        }

        BigDecimal unitPrice = Objects.requireNonNullElseGet(line.getProductUnitPrice(), () -> {
            List<ExMillPrice> prices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(
                    line.getProductId(), millIds);
            return prices.stream()
                    .map(ExMillPrice::getUnitPricePerQuintal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(prices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(prices.size()), 3, RoundingMode.DOWN);
        });

        DirectSaudaProduct newItem = DirectSaudaProduct.builder()
                .productId(line.getProductId())
                .outsourceMainProductId(line.getOutsourceMainProductId())
                .productQuantityPerQuintal(valuePerQuintal)
                .productQuantityPerBag(valuePerBag)
                .unitPricePerQuintal(unitPrice)
                .type(type)
                .purchaseOrderInformationId(poi)
                .build();

        if (DeliveryType.EX_MILL.equals(poi.getDeliveryType())) {
            newItem.setFreightAmount(BigDecimal.ZERO);
            newItem.setAdditionalAmount(BigDecimal.ZERO);
        } else {
            newItem.setFreightAmount(line.getFreightAmount());
            newItem.setAdditionalAmount(line.getAdditionalAmount());
        }

        directSaudaProductRepo.save(newItem);
    }

    private void updateProductLine(PurchaseOrderInformation poi, EditSaudaProductRequest line)
            throws EntityNotFoundException {
        Optional<DirectSaudaProduct> item = directSaudaProductRepo
                .findByIdAndPurchaseOrderInformationIdAndDeletedFalse(line.getId(), poi);

        if (item.isPresent()) {
            applyLineEditsToItem(item.get(), line);
            directSaudaProductRepo.save(item.get());
            return;
        }

        throw new EntityNotFoundException(
                massagesUtil.languageProcess("SalesSaudaHelper.sauda.product.notFound.message", null));
    }

    private void applyProductLineRemovals(PurchaseOrderInformation poi, List<Long> removalIds)
            throws EntityNotFoundException {
        for (Long saudaItemId : removalIds) {
            DirectSaudaProduct item = directSaudaProductRepo
                    .findByIdAndPurchaseOrderInformationIdAndDeletedFalse(saudaItemId, poi)
                    .orElseThrow(() -> new EntityNotFoundException(
                            massagesUtil.languageProcess("SalesSaudaHelper.sauda.product.notFound.message", null)));
            item.setDeleted(true);
            directSaudaProductRepo.save(item);
        }
    }

    private void applyLineEditsToItem(DirectSaudaProduct item, EditSaudaProductRequest line) {
        if (line.getProductId() != null) {
            item.setProductId(line.getProductId());
        }
        if (line.getOutsourceMainProductId() != null) {
            item.setOutsourceMainProductId(line.getOutsourceMainProductId());
        }

        ProductBagMapping pbm = productBagMappingRepo.findById(item.getProductId()).orElse(null);
        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        if (line.getQuantityPerBag() != null) {
            item.setProductQuantityPerBag(line.getQuantityPerBag());
            item.setProductQuantityPerQuintal(getQuintalValueFromBag(line.getQuantityPerBag(), bw, npu));
            item.setType("BAG");
        } else if (line.getQuantityPerUnit() != null) {
            item.setProductQuantityPerQuintal(line.getQuantityPerUnit());
            item.setProductQuantityPerBag(getBagValueFromQuintal(line.getQuantityPerUnit(), bw, npu));
            item.setType("QUINTAL");
        }

        if (line.getProductUnitPrice() != null) {
            item.setUnitPricePerQuintal(line.getProductUnitPrice());
        }
        if (line.getFreightAmount() != null) {
            item.setFreightAmount(line.getFreightAmount());
        }
        if (line.getAdditionalAmount() != null) {
            item.setAdditionalAmount(line.getAdditionalAmount());
        }
    }
}
