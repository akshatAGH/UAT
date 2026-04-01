/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.contactmanagement;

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
@Table(name = "customer")
@DynamicUpdate
@Audited
public class Customer extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String nameHindi;
    private String address;
    private String addressHindi;
    private String contactNumber;
    @Column(unique = true)
    private String whatsappNumber;
    private String email;
    private String state;
    private String stateHindi;
    @Column(name = "is_favourite")
    private boolean favourite;
    private String profileImage;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> segmentIds;
    private boolean block;

    @Column(name = "purchase_supplier")
    private boolean purchaseSupplier;
    @Column(name = "sales_supplier")
    private boolean salesSupplier;

    private Long associatedRegion;
    private Long associatedPriceMillForSales;

    private String tallyPartyLedger;

    private String languagePreference;

    private String panNumber;
    //new field gst number
    private String gstNumber;

    // moved from Party
    private boolean distributor;
    private boolean trader;

    private Double latitude;
    private Double longitude;
}
