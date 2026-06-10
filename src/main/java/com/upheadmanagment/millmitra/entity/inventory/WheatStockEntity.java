/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
/**
 * {@code created_at} is the business date for this daily wheat-stock row.
 * Uses the inherited {@link BaseEntity#getCreatedAt()} mapping only — a duplicate
 * subclass field caused Hibernate to skip the column on INSERT (NULL in DB).
 * {@code updatable = false} keeps the business date immutable after creation.
 */
@AttributeOverride(name = "createdAt", column = @Column(name = "created_at", updatable = false))
public class WheatStockEntity extends BaseEntity {

    /** Business-day anchor timezone (application runs in IST; DB JDBC may store UTC). */
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    /** Daily wheat-stock rows are keyed at 06:00 IST so UTC storage stays on the same calendar day. */
    public static final int BUSINESS_DAY_START_HOUR = 6;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private BigDecimal opening;

    private BigDecimal received;

    private BigDecimal consumed;

    /** Admin-entered manual adjustment (positive = add to stock, negative = reduce stock). */
    private BigDecimal adjustment;

    /**
     * Normalizes a calendar day to {@value #BUSINESS_DAY_START_HOUR}:00 in {@link #BUSINESS_ZONE}.
     */
    public static LocalDateTime businessDayAnchor(LocalDate date) {
        LocalDate resolved = Objects.requireNonNullElse(date, LocalDate.now(BUSINESS_ZONE));
        return resolved.atTime(BUSINESS_DAY_START_HOUR, 0, 0);
    }

    /**
     * Normalizes the local-date portion of {@code dateTime} to the business-day anchor.
     */
    public static LocalDateTime businessDayAnchor(LocalDateTime dateTime) {
        if (dateTime == null) {
            return businessDayAnchor(LocalDate.now(BUSINESS_ZONE));
        }
        return businessDayAnchor(dateTime.toLocalDate());
    }

    /**
     * Sets the business date stored in {@code created_at}. Call before the first persist
     * when the record represents a specific calendar day (not "now").
     */
    public void assignBusinessDate(LocalDateTime businessDate) {
        setCreatedAt(businessDayAnchor(businessDate));
    }

    @PrePersist
    public void ensureCreatedAtIsSet() {
        if (getCreatedAt() == null) {
            setCreatedAt(businessDayAnchor(LocalDate.now(BUSINESS_ZONE)));
        }
    }
}
