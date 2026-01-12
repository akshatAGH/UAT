/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class InwardWeightDTO extends BaseDTO {
    private Long shipmentId;
    private Long SaudaId;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime weightTime;

    @JsonInclude(value = ALWAYS)
    private BigDecimal grossWeight;

    @JsonInclude(value = ALWAYS)
    private BigDecimal tareWeight;

    @JsonInclude(value = ALWAYS)
    private BigDecimal extraWeight;

    @JsonInclude(value = ALWAYS)
    private BigDecimal netWeight;

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private Boolean isClaimed; // true if the Shipping weight > Inward Net weight :: shortage

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private BigDecimal weightDifference; // Shipping weight - Inward Net weight

    private BigDecimal suggestedAmount;
    private BigDecimal acceptedAmount;
}
