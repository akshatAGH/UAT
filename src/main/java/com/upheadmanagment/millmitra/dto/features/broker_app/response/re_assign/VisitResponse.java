/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO for Visit Response
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VisitResponse extends BaseDTO {
    private Long id;
    private Long userId;
    private Long customerId;
    private String currentLocation;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime visitTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate visitDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime visitStart;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime visitEnd;

    private VisitStatus visitStatus;
}

