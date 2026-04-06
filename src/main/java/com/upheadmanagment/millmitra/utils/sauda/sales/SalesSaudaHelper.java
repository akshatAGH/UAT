/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils.sauda.sales;

import com.upheadmanagment.millmitra.entity.settings.sales.ProductSaudaIdParams;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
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
     * Placeholder for future methods or logic.
     * <p>
     * Logic: value multiply by bag weight to get the equivalent weight in kgs.
     * Then divide by 100 to get the equivalent in quintals.
     *
     * @param value The value in bags.
     * @return The equivalent value in quintals.
     */
    public BigDecimal getQuintalValueFromBag(BigDecimal value, double bagWeight) {
        // 1 Quintal = 100 Kg
        BigDecimal totalWeightInKg = Objects.requireNonNullElse(value, BigDecimal.ZERO).multiply(BigDecimal.valueOf(bagWeight));
        return totalWeightInKg.divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN);
    }

    /**
     * getBagValueFromQuintal - Converts value from quintals to bags.
     * Logic: Multiplies the value in quintals by 100 to get the equivalent in kgs.
     * Then divides by the bag weight to get the equivalent in bags.
     *
     * @param value The value in quintals.
     * @return The equivalent value in bags.
     */
    public BigDecimal getBagValueFromQuintal(BigDecimal value, double bagWeight) {
        // 1 Quintal = 100 Kg
        BigDecimal totalWeightInKg = Objects.requireNonNullElse(value, BigDecimal.ZERO).multiply(BigDecimal.valueOf(100));
        return totalWeightInKg.divide(BigDecimal.valueOf(bagWeight), 3, RoundingMode.DOWN);
    }

    public BigDecimal getQuintalPriceFromBagPrice(BigDecimal perBagPrice, BigDecimal bagWeight) {
        return Objects.requireNonNullElse(perBagPrice, BigDecimal.ZERO).divide(Objects.requireNonNullElse(bagWeight, BigDecimal.ONE).equals(BigDecimal.ZERO) ? BigDecimal.ONE : Objects.requireNonNullElse(bagWeight, BigDecimal.ONE), 5, RoundingMode.CEILING).multiply(BigDecimal.valueOf(100));
    }

    /**
     * getBagPriceFromQuintalPrice - Converts price per quintal to price per bag.
     * Logic: perQuintalPrice * bagWeight / 100
     *
     * @param perQuintalPrice The price per quintal.
     * @param bagWeight       The weight of one bag in kg.
     * @return The equivalent price per bag.
     */
    public BigDecimal getBagPriceFromQuintalPrice(BigDecimal perQuintalPrice, BigDecimal bagWeight) {
        BigDecimal weight = Objects.requireNonNullElse(bagWeight, BigDecimal.ZERO);
        if (weight.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return Objects.requireNonNullElse(perQuintalPrice, BigDecimal.ZERO)
                .multiply(weight)
                .divide(BigDecimal.valueOf(100), 5, RoundingMode.HALF_UP);
    }
}
