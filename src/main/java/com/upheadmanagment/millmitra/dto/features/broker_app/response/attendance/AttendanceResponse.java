/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.enums.features.AttendanceStatus;
import com.upheadmanagment.millmitra.enums.features.DayOfWeek;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * AttendanceResponse Data Transfer Object for Attendance entity.
 *
 * @author AKSHAT GARG
 * @since 15-12-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AttendanceResponse extends BaseDTO {

    private Long id;
    private Long userId;
    private String currentLocation;
    private String selfieUrl;

    private DayOfWeek dayOfWeek;
    private AttendanceStatus attendanceStatus; // e.g., Present, Absent, Leave
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate attendanceDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime checkInTime;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime checkOutTime;

    private Double latitude;
    private Double longitude;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO user;
}

