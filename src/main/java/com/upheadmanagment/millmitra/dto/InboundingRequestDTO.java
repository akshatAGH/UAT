/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.enums.SaudaStatus;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InboundingRequestDTO extends BaseDTO{
    public Long brokerId;
    public Long ShipmentId;
    public Long saudaId;
    public Long inwardBagDetailsId;
    public Long qcReportId;
    public Long qcReportWeightId;

    public Long packageAmount;
    public BigDecimal totalWeight;
    public BigDecimal moisture;
    public BigDecimal hectoLitre;
    public BigDecimal gluten;
    public SaudaStatus saudaStatus;
}
