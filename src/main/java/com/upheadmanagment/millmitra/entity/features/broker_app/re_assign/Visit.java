/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.entity.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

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
    private Long customerId; // retailer OR distributor
    private String currentLocation;
    private LocalTime visitTime;
    private LocalDate visitDate;
    private LocalTime visitStart;
    private LocalTime visitEnd;

    @Enumerated(EnumType.STRING)
    private VisitStatus visitStatus;

    @OneToOne(mappedBy = "visit", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Feedback feedback;

}
