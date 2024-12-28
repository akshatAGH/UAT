/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.serializer.ListToJsonConverter;
import com.upheadmanagment.millmitra.serializer.MapToJsonConverter;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "draft_bhaav")
public class DraftBhaav extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int trucks;

    @Column(name = "price")
    private BigDecimal price;

    private LocalDateTime expectedDeliveryDate;

    private Long state;

    private boolean isActive;

    @Column(name = "mill_ids", columnDefinition = "json")
    @Convert(converter = ListToJsonConverter.class)
    private List<Long> millIds;

    @Column(columnDefinition = "json")
    @Convert(converter = MapToJsonConverter.class)
    private Map<Long, BigDecimal> priceBook;

    private String requestType;

    @Column(columnDefinition = "json")
    @Convert(converter = ListToJsonConverter.class)
    private List<Long> brokerIds;

    @Column(columnDefinition = "json")
    @Convert(converter = ListToJsonConverter.class)
    private List<Long> partyIds;

    @Column(columnDefinition = "json")
    @Convert(converter = ListToJsonConverter.class)
    private List<Long> segmentIds;

    private boolean draft;
    private boolean approved;
}
