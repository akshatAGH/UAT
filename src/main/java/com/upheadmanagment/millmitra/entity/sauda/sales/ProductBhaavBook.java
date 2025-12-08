/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.sales;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import com.upheadmanagment.millmitra.serializer.MapSerializerLongAndBigDecimal;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "product_bhaav_book")
@DynamicUpdate
@Audited
public class ProductBhaavBook extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private boolean active;

    @Column(name = "product_ids", columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> productIds;

    @Column(name = "mill_ids", columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> millIds;

    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerLongAndBigDecimal.class)
    private Map<Long, BigDecimal> productPriceListPerQuintal;

    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerLongAndBigDecimal.class)
    private Map<Long, BigDecimal> productPriceListListPerBag;

    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerLongAndBigDecimal.class)
    private Map<Long, BigDecimal> freightPriceList;


    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerLongAndBigDecimal.class)
    private Map<Long, BigDecimal> additionalExpensesListPerQuintal;

    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerLongAndBigDecimal.class)
    private Map<Long, BigDecimal> additionalExpensesListListPerBag;
}
