/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils.sauda.sales;

import com.upheadmanagment.millmitra.entity.settings.sales.PoNumberParams;
import com.upheadmanagment.millmitra.entity.settings.sales.ProductSaudaIdParams;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.repository.sauda.sales.PoNumberParamsRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaIdParamsRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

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
    public String nextSequentialNumerical(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
        if (!lastUpdatedAt.toLocalDate().isEqual(LocalDate.now())) {
            lastSuffixSequence = null;
        }
        if (!StringUtils.hasLength(lastSuffixSequence)) {
            return String.format("%0" + length + "d", 0);
        } else {
            Long nextValue = Long.parseLong(lastSuffixSequence) + 1;
            if (nextValue.toString().length() >= length) {
                return nextValue.toString().substring(nextValue.toString().length() - Math.toIntExact(length));
            } else {
                return String.format("%0" + length + "d", nextValue);
            }
        }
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
}
