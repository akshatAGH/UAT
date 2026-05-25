/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.challan;

import com.upheadmanagment.millmitra.entity.challan.ChallanItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Allocates product-level dispatched bag totals across individual challan item rows (FIFO by item id).
 * Prevents split lines for the same product (e.g. DALIA 20 bags + 2 bags) from each receiving the full aggregate.
 */
public final class ChallanDeliveredQuantityAllocator {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private ChallanDeliveredQuantityAllocator() {
    }

    public record ChallanLine(long challanItemId, Long productId, BigDecimal plannedBags) {
    }

    /**
     * Distributes {@code deliveredQuantityByProductId} across challan lines per product using FIFO by {@code challanItemId}.
     */
    public static Map<Long, BigDecimal> allocate(List<ChallanLine> lines, Map<Long, BigDecimal> deliveredQuantityByProductId) {
        if (lines == null || lines.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> safeProductTotals = deliveredQuantityByProductId == null
                ? Map.of()
                : deliveredQuantityByProductId;

        Map<Long, List<ChallanLine>> byProduct = lines.stream()
                .filter(line -> line.productId() != null)
                .collect(Collectors.groupingBy(ChallanLine::productId));

        Map<Long, BigDecimal> result = new HashMap<>();
        for (Map.Entry<Long, List<ChallanLine>> entry : byProduct.entrySet()) {
            Long productId = entry.getKey();
            List<ChallanLine> productLines = new ArrayList<>(entry.getValue());
            productLines.sort(Comparator.comparingLong(ChallanLine::challanItemId));

            BigDecimal remaining = Objects.requireNonNullElse(
                    safeProductTotals.get(productId), ZERO);
            for (int i = 0; i < productLines.size(); i++) {
                ChallanLine line = productLines.get(i);
                BigDecimal planned = nullSafe(line.plannedBags());
                BigDecimal allocated = remaining.min(planned);
                if (i == productLines.size() - 1 && remaining.compareTo(allocated) > 0) {
                    allocated = remaining;
                }
                result.put(line.challanItemId(), allocated);
                remaining = remaining.subtract(allocated).max(ZERO);
            }
        }

        for (ChallanLine line : lines) {
            if (line.productId() == null) {
                result.putIfAbsent(line.challanItemId(), ZERO);
            }
        }
        return result;
    }

    /**
     * Re-splits stored per-item values when every line for a product incorrectly holds the same aggregate total.
     */
    public static Map<Long, BigDecimal> reallocateFromStoredValues(
            List<ChallanItem> items,
            Function<ChallanItem, Long> productIdResolver,
            Function<ChallanItem, BigDecimal> plannedBagsResolver) {
        if (items == null || items.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<ChallanItem>> byProduct = new HashMap<>();
        for (ChallanItem item : items) {
            if (item.getId() == null) {
                continue;
            }
            Long productId = productIdResolver.apply(item);
            if (productId == null) {
                continue;
            }
            byProduct.computeIfAbsent(productId, k -> new ArrayList<>()).add(item);
        }

        Map<Long, BigDecimal> productTotals = new HashMap<>();
        for (Map.Entry<Long, List<ChallanItem>> entry : byProduct.entrySet()) {
            List<ChallanItem> group = entry.getValue();
            BigDecimal productTotal = group.stream()
                    .map(ChallanItem::getActualDeliveredQuantity)
                    .filter(Objects::nonNull)
                    .max(BigDecimal::compareTo)
                    .orElse(ZERO);
            productTotals.put(entry.getKey(), productTotal);
        }

        List<ChallanLine> lines = items.stream()
                .filter(item -> item.getId() != null && productIdResolver.apply(item) != null)
                .sorted(Comparator.comparing(ChallanItem::getId))
                .map(item -> new ChallanLine(
                        item.getId(),
                        productIdResolver.apply(item),
                        plannedBagsResolver.apply(item)))
                .toList();

        return allocate(lines, productTotals);
    }

    public static BigDecimal nullSafe(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    public static BigDecimal resolvePlannedBags(ChallanItem item, Function<ChallanItem, BigDecimal> quintalToBagsFallback) {
        if (item == null) {
            return ZERO;
        }
        if (item.getQuantityToDispatchInBags() != null) {
            return item.getQuantityToDispatchInBags();
        }
        if (quintalToBagsFallback != null && item.getQuantityToDispatch() != null) {
            BigDecimal derived = quintalToBagsFallback.apply(item);
            return derived != null ? derived : ZERO;
        }
        return ZERO;
    }
}
