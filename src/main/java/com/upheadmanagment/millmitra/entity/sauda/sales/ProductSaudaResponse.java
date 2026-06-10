/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.sales;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.MassageStatus;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.LastModifiedBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class ProductSaudaResponse extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String productSaudaId;
    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    @Column(name = "mill_ids", columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> millIds;

    private Long productBhaavBookId;
    private Long brokerId;
    private Long customerId;
    private Long productId;

    private BigDecimal quantityPerQuintal;
    private BigDecimal quantityPerBag;
    //    private Long stateId;
    private Long regionId;

    private BigDecimal productUnitPrice;
    private BigDecimal freightUnitPrice;
    private BigDecimal additionalExpensivenessPrice;

    @Enumerated(EnumType.STRING)
    private ProductResponse supplierStatus;
    @Enumerated(EnumType.STRING)
    private ProductResponse officerStatus;

    private BigDecimal supplierRequestPrice;
    private BigDecimal officerNegotiatedPrice;
    private BigDecimal latestResponsePrice;


    private LocalDateTime responseTimeStamps;
    @LastModifiedBy
    private Long responseByUserId;
    private boolean negotiationProcess;
    private int negotiationCount;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private MassageStatus sendMassageStatus = MassageStatus.NONE;

    private LocalDateTime expectedDeliveryDate;
    private LocalDateTime saudaExpiry;
    private boolean directDispatch;
    private boolean directRequest;

    private Long purchaseOrderId;
    private Long saudaTermId;
    private String type;

    /**
     * When {@code true} this sales sauda is hidden from the entire application.
     * Only ADMIN can toggle this flag via the dedicated visibility endpoint.
     */
    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;
}
