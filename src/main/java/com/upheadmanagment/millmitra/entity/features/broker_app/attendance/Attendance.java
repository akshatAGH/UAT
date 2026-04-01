/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.entity.features.broker_app.attendance;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.features.AttendanceStatus;
import com.upheadmanagment.millmitra.enums.features.DayOfWeek;
import com.upheadmanagment.millmitra.utils.jpa.LenientLocalTimeConverter;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Attendance entity representing the attendance record of a sales executive.
 *
 * @author AKSHAT GARG
 * @since 15-12-25
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class Attendance extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String currentLocation;
    private String selfieUrl;
    @Enumerated(EnumType.STRING)
    private DayOfWeek dayOfWeek;
    @Enumerated(EnumType.STRING)
    private AttendanceStatus attendanceStatus;// e.g., Present, Absent, Leave
    private LocalDate attendanceDate;

    @Convert(converter = LenientLocalTimeConverter.class)
    private LocalTime checkInTime;

    @Convert(converter = LenientLocalTimeConverter.class)
    private LocalTime checkOutTime;

    // Location tracking fields
    private Double latitude;
    private Double longitude;
}
