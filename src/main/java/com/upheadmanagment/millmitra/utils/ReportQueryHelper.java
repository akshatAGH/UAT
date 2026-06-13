/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.JpaSort;

import java.time.LocalDateTime;
import java.util.Comparator;

public final class ReportQueryHelper {

    private ReportQueryHelper() {
    }

    public static Sort.Direction parseCreatedAtOrder(String order) {
        return "ASC".equalsIgnoreCase(order) ? Sort.Direction.ASC : Sort.Direction.DESC;
    }

    public static Sort createdAtNativeSort(Sort.Direction direction) {
        return direction == Sort.Direction.ASC
                ? JpaSort.unsafe("created_at").ascending().and(JpaSort.unsafe("id").ascending())
                : JpaSort.unsafe("created_at").descending().and(JpaSort.unsafe("id").descending());
    }

    public static Sort productSaudaNativeSort(Sort.Direction direction) {
        return direction == Sort.Direction.ASC
                ? JpaSort.unsafe("psr.created_at").ascending().and(JpaSort.unsafe("psr.id").ascending())
                : JpaSort.unsafe("psr.created_at").descending().and(JpaSort.unsafe("psr.id").descending());
    }

    public static Comparator<LocalDateTime> createdAtComparator(Sort.Direction direction) {
        Comparator<LocalDateTime> base = Comparator.nullsLast(Comparator.naturalOrder());
        return direction == Sort.Direction.ASC ? base : base.reversed();
    }

    public static <T extends BaseDTO> Comparator<T> baseDtoCreatedAtComparator(Sort.Direction direction) {
        Comparator<Long> idCmp = direction == Sort.Direction.ASC
                ? Comparator.nullsLast(Comparator.naturalOrder())
                : Comparator.nullsLast(Comparator.reverseOrder());
        return Comparator.comparing(T::getCreatedAt, createdAtComparator(direction))
                .thenComparing(T::getId, idCmp);
    }
}
