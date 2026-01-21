/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * LiveLocationResponse Data Transfer Object for live location tracking.
 *
 * @author GitHub Copilot
 * @since 21-01-26
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LiveLocationResponse {

    private Long userId;
    private String userName;
    private String userPhone;
    private String userRole;
    private Double latitude;
    private Double longitude;
    private String locationAddress;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastUpdated;

    private Double accuracy;
    private Double speed;
    private Long attendanceId;
    private String attendanceStatus;
}
