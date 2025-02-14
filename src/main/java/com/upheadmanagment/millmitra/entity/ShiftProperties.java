/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.Meridiem;
import com.upheadmanagment.millmitra.enums.Shift;
import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
public class ShiftProperties extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Shift shift;
    private int fromHour;
    private int toHour;
    private boolean isStatingShift;
    @Enumerated(EnumType.STRING)
    private Meridiem formHourMeridiem;
    @Enumerated(EnumType.STRING)
    private Meridiem toHourMeridiem;
}
