/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Entity @Data @AllArgsConstructor @NoArgsConstructor @Builder @Table @DynamicUpdate @Audited
public class MonthlyWheatMoisture extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer year;
    /** 1 = January … 12 = December */
    private Integer month;
    /** e.g. 2.50 means 2.50% */
    private BigDecimal moisturePercentage;
    private String notes;
}

