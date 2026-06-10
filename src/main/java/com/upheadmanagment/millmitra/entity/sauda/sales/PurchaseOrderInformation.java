/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.sales;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.serializer.ListSerializerLocalDateTime;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;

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
public class PurchaseOrderInformation extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productSaudaResponseId;

    private String purchaseOrderNumber;
    private LocalDateTime purchaseOrderDate;
    private Long brokerId;
    private Long customerId;
    private String contactName;
    private String mobileNumber;
    private Long stateId;
    private Long regionId;
    private String address;

    private BigDecimal billingAmount;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
    private BigDecimal discount;
    private String discountUnit;
    private BigDecimal GST;
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;
    private String supplierName;

    private LocalDateTime expectedDeliveryDate;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLocalDateTime.class)
    private List<LocalDateTime> scheduledDeliveryDate;
    private LocalDateTime saudaExpiry;
    private boolean networkSauda;
    private boolean swapSauda;

    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;
}
