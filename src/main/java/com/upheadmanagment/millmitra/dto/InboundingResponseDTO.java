/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.QualityCheckReport;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.Shipment;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InboundingResponseDTO extends BaseDTO{
    public Long id;
    public BrokerDTO broker;
    public ShipmentDTO shipment;
    public SaudaBookDTO saudaBook;
    public QualityCheckReportDTO qualityCheckReport;
    //TODO: Add the missing fields (QualityBagReport, QualityCheckReportWeight)
    public Long packageAmount;
    public BigDecimal totalWeight;
    public BigDecimal moisture;
    public BigDecimal hectoLitre;
    public BigDecimal gluten;
}
