/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign;

import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO for Visit Request
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VisitRequest {
    private Long id;
    private Long userId;
    private Long customerId;
    private String currentLocation;

    private LocalTime visitTime;
    private LocalDate visitDate;
    private LocalTime visitStart;
    private LocalTime visitEnd;
    private VisitStatus visitStatus;
}

