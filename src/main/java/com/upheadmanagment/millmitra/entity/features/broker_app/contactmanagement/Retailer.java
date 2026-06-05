/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "retailer")
@DynamicUpdate
@Audited
@Deprecated // Now use in code it totally move connection to broker table
public class Retailer extends BaseEntity {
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
    private boolean block;

    private Long associatedRegion;
    private Long associatedPriceMillForSales;

    private String tallyPartyLedger;
    private String languagePreference;

    private String panNumber;
    //new field gst number
    private String gstNumber;
    private Long associatedTrader;

    private Double latitude;
    private Double longitude;
    private Long routeId;
}
