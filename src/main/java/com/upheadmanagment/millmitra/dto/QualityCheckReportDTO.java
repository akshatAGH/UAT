/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QualityCheckReportDTO extends BaseDTO{
    private String saudaId;
    private Long ShipmentId;
    private Long processBy;
    private Long batchNumber;
    private Long elementId;
    private boolean claim;
    private BigDecimal claimAmount;
    @JsonInclude(value = JsonInclude.Include.ALWAYS)
    @JsonProperty(defaultValue = "0.00")
    private BigDecimal moisture;
    @JsonInclude(value = JsonInclude.Include.ALWAYS)
    @JsonProperty(defaultValue = "0.00")
    private BigDecimal hectorLiter;
    @JsonInclude(value = JsonInclude.Include.ALWAYS)
    @JsonProperty(defaultValue = "0.00")
    private BigDecimal refraction;
}
