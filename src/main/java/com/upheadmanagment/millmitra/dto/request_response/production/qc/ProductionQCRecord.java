/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production.qc;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.enums.production.Shift;

import java.time.LocalDateTime;

public record ProductionQCRecord(
        Long id,
        Long referenceId,
        String shiftId,
        Shift shift,
        Long productBagMappingId,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS")
        LocalDateTime createdAt,
        QCValues qcValues
) {
    public record QCValues(
            String moisture,
            String hectorLiter,
            String refraction,
            String gluten,
            String glutenType,
            String sedimentationValue
    ) {
    }
}
