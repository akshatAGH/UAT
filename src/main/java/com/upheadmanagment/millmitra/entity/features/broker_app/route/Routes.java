/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.features.broker_app.route;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Routes entity representing a route in the system.
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class Routes extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long millId;
    private String routeName;
    private String areaCovered;
    @Column(precision = 10, scale = 8)
    private BigDecimal latitude;
    @Column(precision = 10, scale = 8)
    private BigDecimal longitude;
    private double radiusInKm;
}
