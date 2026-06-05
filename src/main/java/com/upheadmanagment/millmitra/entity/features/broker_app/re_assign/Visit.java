/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.entity.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.features.VisitPartyType;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Entity representing a Visit made by a sales executive to a customer (retailer or distributor).
 * It captures details such as the location, time, date, and status of the visit.
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class Visit extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId; // sales executive id
    private Long visitTo; // retailer OR distributor OR trader
    @Enumerated(EnumType.STRING)
    private VisitPartyType visitToType;
    private String visitLocation;

    private LocalDateTime visitStart;
    private LocalDateTime visitEnd;
    private LocalDateTime reVisitDate;
    @Enumerated(EnumType.STRING)
    private VisitStatus visitStatus;
    //geo tagging
    private Double latitude;
    private Double longitude;
    private List<String> imageUrls;
    private Long routeId;

}
