/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward.qc;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.helper.QCDynamicField;
import com.upheadmanagment.millmitra.enums.purchase.QualityCheckType;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import com.upheadmanagment.millmitra.serializer.MapSerializerStringWithQCDynamicField;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;
import org.springframework.data.jpa.convert.threeten.Jsr310JpaConverters;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "quality-check-report")
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class QualityCheckReport extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long saudaId;
    private Long shipmentId;
    private Long processBy;
    private Long batchNumber;
    private Long elementId;
    private boolean claim;
    private BigDecimal claimAmount;

    @Enumerated(EnumType.STRING)
    private QualityCheckType qualityCheckType;

    private BigDecimal moisture;
    @Enumerated(EnumType.STRING)
    private FormSuffix moistureSuffix;
    private BigDecimal hectorLiter;
    @Enumerated(EnumType.STRING)
    private FormSuffix hectorLiterSuffix;
    private BigDecimal refraction;
    @Enumerated(EnumType.STRING)
    private FormSuffix refractionSuffix;
    private BigDecimal gluten;
    @Enumerated(EnumType.STRING)
    private FormSuffix glutenSuffix;
    private String glutenType;
    private BigDecimal sedimentationValue;
    @Enumerated(EnumType.STRING)
    private FormSuffix sedimentationValueSuffix;

    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = MapSerializerStringWithQCDynamicField.class)
    Map<String, QCDynamicField> qcDynamicFields;

    private LocalDateTime stateAt;

    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;
}
