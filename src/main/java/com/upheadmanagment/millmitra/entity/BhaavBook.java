/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.converter.ListToJsonConverter;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "bhaav_book")
public class BhaavBook extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private BigDecimal quantity;

    private Long trucks;

    @Column(name = "price")
    private BigDecimal price;

    private LocalDateTime deliveryDate;

    private Long state;

    private boolean isActive;

    @Column(name = "mill_ids", columnDefinition = "json")
    @Convert(converter = ListToJsonConverter.class)
    private List<Long> millIds;
}
