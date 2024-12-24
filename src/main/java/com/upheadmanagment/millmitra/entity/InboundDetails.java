/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.SaudaStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "inbound_details")
@DynamicUpdate
@DynamicInsert
public class InboundDetails extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long brokerId;
    public Long ShipmentId;
    public Long saudaId;
    public Long inwardBagDetailsId;
    public Long qcReportId;
    public Long inwardWeightId;

    public Long packageAmount;
    public BigDecimal moisture;
    public BigDecimal hectoLitre;
    public BigDecimal gluten;
    public SaudaStatus saudaStatus;
}
