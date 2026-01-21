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
import lombok.*;

import java.time.LocalDateTime;

/**
 * LocationLogResponse Data Transfer Object for location log entity.
 *
 * @author GitHub Copilot
 * @since 21-01-26
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LocationLogResponse extends BaseDTO {

    private Long id;
    private Long userId;
    private Long attendanceId;
    private Double latitude;
    private Double longitude;
    private String locationAddress;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime loggedAt;

    private Double accuracy;
    private Double speed;
    private Double altitude;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO user;
}
