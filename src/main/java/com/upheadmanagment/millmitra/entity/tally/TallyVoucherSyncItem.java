/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.tally;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entity representing a single voucher line item within a TallyVoucherSync batch.
 *
 * @author SUNIT MAL
 * @since 24-02-26
 */
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "tally_voucher_sync_item")
@DynamicUpdate
public class TallyVoucherSyncItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tally_voucher_sync_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private TallyVoucherSync tallyVoucherSync;

    @Column(name = "voucher_type")
    private String voucherType;

    @Column(name = "voucher_number")
    private String voucherNumber;

    @Column(name = "voucher_date")
    private LocalDate voucherDate;

    @Column(name = "ledger_name")
    private String ledgerName;

    @Column(name = "amount", precision = 15, scale = 2)
    private BigDecimal amount;
}

