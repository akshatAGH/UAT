/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.DeliveryType;
import com.upheadmanagment.millmitra.serializer.MapToJsonConverter;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
public class PurchaseOrderInformation extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productSaudaResponseId;

    private Long purchaseOrderNumber;
    private LocalDateTime purchaseOrderDate;
    private Long brokerId;
    private Long customerId;
    private String contactName;
    private String mobileNumber;
    private Long stateId;
    private String address;
    private Long productId;
    private BigDecimal productQuantityPerQuintal;
    private BigDecimal productQuantityPerBag;
    
    private BigDecimal billingAmount;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
    private BigDecimal discount;
    private BigDecimal GST;
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    private LocalDateTime expectedDeliveryDate;
    private String type;
}
