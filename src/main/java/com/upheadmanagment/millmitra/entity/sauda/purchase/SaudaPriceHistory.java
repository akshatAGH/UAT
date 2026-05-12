/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.purchase;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Tracks every price change made to a committed SaudaBook via the editDeal API.
 * Each row records the old price, new price, who changed it, and when.
 *
 * @author SUNIT MAL
 * @since 08-05-26
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "sauda_price_history", indexes = {
        @Index(name = "idx_sauda_price_history_sauda_book_id", columnList = "saudaBookId")
})
@DynamicUpdate
@Audited
public class SaudaPriceHistory extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * FK to {@link SaudaBook#getId()}
     */
    @Column(nullable = false)
    private Long saudaBookId;

    /**
     * Denormalised human-readable sauda ID for quick display (e.g. "S-ABC-001").
     */
    private String saudaId;

    /**
     * Price before the change.
     */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal oldPrice;

    /**
     * Price after the change.
     */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal newPrice;

    /**
     * ID of the user who performed the change.
     * Populated from {@code userAuthProvider.getUser().getId()}.
     */
    private Long changedBy;

    /**
     * Timestamp of the change (Asia/Kolkata).
     */
    @Column(nullable = false)
    private LocalDateTime changedAt;

    /**
     * Optional free-text reason/note supplied by the editor.
     */
    private String remarks;
}


