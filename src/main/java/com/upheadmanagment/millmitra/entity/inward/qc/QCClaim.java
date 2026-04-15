/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward.qc;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.helper.QCClaimDynamicInformation;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.serializer.MapSerializerStringWithQCClaimDynamicInformation;
import com.upheadmanagment.millmitra.serializer.MapSerializerStringWithQCDynamicField;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class QCClaim extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long qualityCheckReportId;

    private boolean moistureClaim;
    private boolean hectorLiterClaim;
    private boolean refractionClaim;
    private boolean glutenClaim;
    private boolean sedimentationValueClaim;

    private BigDecimal moistureClaimAmount;
    private BigDecimal hectorLiterClaimAmount;
    private BigDecimal refractionClaimAmount;
    private BigDecimal glutenClaimAmount;
    private BigDecimal sedimentationValueClaimAmount;

    private BigDecimal moistureClaimPercentage;
    private BigDecimal hectorLiterClaimPercentage;
    private BigDecimal refractionClaimPercentage;
    private BigDecimal glutenClaimPercentage;
    private BigDecimal sedimentationValueClaimPercentage;

    @Enumerated(EnumType.STRING)
    private ResponseStatus moistureClaimStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus hectorLiterClaimStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus refractionClaimStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus glutenClaimStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus sedimentationValueClaimStatus;

    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = MapSerializerStringWithQCClaimDynamicInformation.class)
    Map<String, QCClaimDynamicInformation> qcDynamicFields;
}
