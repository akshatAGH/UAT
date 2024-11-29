/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "sauda")
public class Sauda extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sauda_id", unique = true, nullable = false, updatable = false)
    @GenericGenerator(name = "uuid", strategy = "org.hibernate.id.UUIDGenerator")
//    @GeneratedValue(generator = "uuid")
    private String saudaId;

    @Column(name = "merchant_id")
    private Long merchantId;

    @Column(name = "price")
    private BigDecimal price;

//    @PrePersist
//    private void generateSaudaId() {
//        if (this.saudaId == null) {
//            this.saudaId = UUID.randomUUID().toString();
//        }
//    }
}
