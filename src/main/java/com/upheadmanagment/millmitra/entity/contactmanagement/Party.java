/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.contactmanagement;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "party", indexes = {
        @Index(name = "idx_party_name", columnList = "name"),
        @Index(name = "idx_party_whatsapp_number", columnList = "whatsappNumber")
})
@DynamicUpdate
@Audited
public class Party extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonBackReference
    private String name;

    private String nameHindi;
    private String address;
    private String addressHindi;
    private String contactNumber;
    @Column(unique = true)
    private String whatsappNumber;
    private String state;
    private String stateHindi;
    @Column(name = "is_favourite")
    private boolean favourite;
    private String profileImage;

    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> brokerIds;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> segmentIds;

    @Column(nullable = false)
    private Boolean distributor;

    @Column(nullable = false)
    private Boolean retailer;

    private boolean block;

    @Column(name = "purchase_supplier")
    private boolean purchaseSupplier;
    @Column(name = "sales_supplier")
    private boolean salesSupplier;

    private String tallyPartyLedger;
    private String tallyPartyState;
    private Long associatedState;
    private Long associatedPriceMillForPurchase;
    private String languagePreference;
    private String panNumber;
    // TDS percentage applicable for this party. Using Double to allow null when not set.
    private double tdsPercentage;

    // Bank / payment account information
    private String accountName;
    private String accountNumber;
    private String ifscCode;
    private String bankName;
    private String bankBranch;
    private String bankAddress;
}
