/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.settings.sales;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.Separator;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

/**
 * PoNumberParams - Admin-manageable configuration for auto-generating Purchase Order Numbers.
 * <p>
 * Format: {@code DDMMYY{separator}{SQ}} e.g. {@code 100426-01}
 * <ul>
 *   <li>{@code DDMMYY} – current date in day-month-2-digit-year format</li>
 *   <li>{@code separator} – configurable separator (default DASH)</li>
 *   <li>{@code SQ} – sequential number padded to {@code sequenceLength} digits, resets daily</li>
 * </ul>
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "purchase_order_number_params")
@DynamicUpdate
@Audited
public class PoNumberParams extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Optional prefix prepended before the date segment. Leave null / empty for none.
     */
    private String prefix;

    /**
     * Separator between date and sequence (e.g. DASH → "-"). Default: DASH.
     */
    @Enumerated(EnumType.STRING)
    private Separator fieldSeparator;

    /**
     * Number of digits for the sequential part (e.g. 2 → 01, 02 …). Default: 2.
     */
    private Long sequenceLength;

    /**
     * Last generated sequence value (persisted to support increment-per-day logic).
     * Cleared automatically when the date changes.
     */
    private String lastSuffixSequence;
}

