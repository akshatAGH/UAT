/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.prices;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entity to store daily wheat prices.
 * If no price is set for a day, the system will fallback to the last BhaavBook price.
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"price_date", "mill_id"})
})
@DynamicUpdate
@Audited
public class DailyWheatPrice extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The date for which this wheat price is applicable.
     */
    @Column(name = "price_date", nullable = false)
    private LocalDate priceDate;

    /**
     * Mill ID for which this price is set.
     */
    @Column(name = "mill_id")
    private Long millId;

    /**
     * Wheat price per quintal.
     */
    @Column(nullable = false)
    private BigDecimal pricePerQuintal;

    /**
     * Optional: Source of the price (MANUAL or BHAAV_BOOK).
     */
    @Column(length = 20)
    private String priceSource;

    /**
     * Reference to BhaavBook ID if price was fetched from BhaavBook.
     */
    private Long bhaavBookId;
}

