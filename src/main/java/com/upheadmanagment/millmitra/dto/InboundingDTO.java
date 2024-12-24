/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import lombok.*;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InboundingDTO extends BaseDTO{
    public String truckNumber;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS",timezone = "Asia/Kolkata")
    public LocalDateTime arrivalDate;;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long brokerId;
    public Long ShipmentId;
    public Long saudaId;
    public Long inwardBagDetailsId;
    public Long qcReportId;
    public Long inwardWeightId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Long transactionId;
    public String driverName;
    public String truckImage;
    public String invoiceImage;
    public String driverImage;
    public Long packageAmount;
    public SaudaStatus saudaStatus;
    public Float moisture;
    public Float hl;
    public Float gl;
}
