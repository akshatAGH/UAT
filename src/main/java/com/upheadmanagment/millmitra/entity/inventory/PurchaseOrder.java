/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table(name = "purchase_order", indexes = {
        @Index(name = "idx_po_invoice_number", columnList = "invoiceNumber", unique = true),
        @Index(name = "idx_po_po_number", columnList = "poNumber"),
        @Index(name = "idx_po_po_date", columnList = "poDate"),
        @Index(name = "idx_po_requisition_id", columnList = "requisitionId"),
        @Index(name = "idx_po_supplier_id", columnList = "supplier_id"),
        @Index(name = "idx_po_order_date", columnList = "orderDate")
})
@DynamicUpdate
@Audited
@ToString(exclude = {"items"})
public class PurchaseOrder extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Unique invoice / Bill number
     */
    @Column(nullable = false, unique = true)
    private String invoiceNumber;

    /**
     * Purchase Order number (e.g. PO-2526-001)
     */
    private String poNumber;

    /**
     * Purchase Order date
     */
    private LocalDate poDate;

    /**
     * Back-reference to the requisition group this PO was raised from
     */
    private String requisitionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private InventorySupplier supplier;

    @Column(nullable = false)
    private LocalDate orderDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private InventoryEnums.PurchaseOrderStatus status = InventoryEnums.PurchaseOrderStatus.DRAFT;

    // ── Billing Information ──────────────────────────────────────────────────

    /**
     * Sum of all line-item totals (before GST)
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal totalAmount;

    /**
     * SGST percentage applied (e.g. 9 for 9%)
     */
    @Column(precision = 5, scale = 2)
    private BigDecimal sgstPercentage;

    /**
     * CGST percentage applied (e.g. 9 for 9%)
     */
    @Column(precision = 5, scale = 2)
    private BigDecimal cgstPercentage;

    /**
     * Computed SGST amount = totalAmount * sgstPercentage / 100
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal sgstAmount;

    /**
     * Computed CGST amount = totalAmount * cgstPercentage / 100
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal cgstAmount;

    /**
     * IGST percentage applied (e.g. 18 for 18%) — used for inter-state purchases instead of SGST+CGST
     */
    @Column(precision = 5, scale = 2)
    private BigDecimal igstPercentage;

    /**
     * Computed IGST amount = totalAmount * igstPercentage / 100
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal igstAmount;

    /**
     * totalAmount + sgstAmount + cgstAmount + igstAmount
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal totalWithGst;

    /**
     * Optional free-text notes / terms
     */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /**
     * User-editable Tally voucher number sent in inventory purchase voucher preview.
     */
    private String tallyVoucherNumber;

    // ── Line Items ───────────────────────────────────────────────────────────

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference
    @Builder.Default
    private List<PurchaseOrderItem> items = new ArrayList<>();
}

