/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.DeliveryType;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
public class ProductSaudaResponse extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productSaudaId;
    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    private Long ProductBhaavBook;
    private Long brokerId;
    private Long partyId;

    private BigDecimal quantity;
    private Long state;

    private BigDecimal productUnitPrice;
    private BigDecimal freightUnitPrice;

    @Enumerated(EnumType.STRING)
    private ProductResponse supplierStatus;
    @Enumerated(EnumType.STRING)
    private ProductResponse officerStatus;

    private BigDecimal brokerRequestPrice;
    private BigDecimal officerNegotiatedPrice;
    private BigDecimal latestResponsePrice;


    private LocalDateTime responseTimeStamps;
    private Long responseBy;
    private boolean inNegotiationProcess;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private MassageStatus sendMassageStatus = MassageStatus.NONE;

    private LocalDateTime expectedDeliveryDate;
}
