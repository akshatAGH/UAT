/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;


import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class InwardWeightDTO extends BaseDTO{
    private Long shipmentId;
    private Long SaudaId;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS",timezone = "Asia/Kolkata")
    private LocalDateTime weightTime;
    @JsonInclude(value = JsonInclude.Include.ALWAYS)
    @JsonProperty(defaultValue = "0.00")
    private BigDecimal grossWeight;
    @JsonInclude(value = JsonInclude.Include.ALWAYS)
    @JsonProperty(defaultValue = "0.00")
    private BigDecimal tareWeight;
    @JsonInclude(value = JsonInclude.Include.ALWAYS)
    @JsonProperty(defaultValue = "0.00")
    private BigDecimal netWeight;
}
