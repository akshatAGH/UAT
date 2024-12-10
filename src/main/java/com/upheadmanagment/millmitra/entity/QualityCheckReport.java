/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "quality-check-report")
public class QualityCheckReport extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sauda_id")
    private String saudaId;

    @Column(name = "is_quality_check_passed")
    private Boolean isQualityCheckPassed;

    @Column(name = "shipment_id")
    private Long ShipmentId;

    @Column(name = "approved_by")
    private String approvedBy;


}
