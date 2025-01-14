/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class DispatchDeliveryDTO extends BaseDTO {
    private Long transporterId;
    private Long productSaudaResponseId;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal freightAmount;

    private BigDecimal quantityPerUnit;
    private BigDecimal quantityPerBag;

    private BigDecimal vehicleNumber;
    private String dispatchLocation;
    private LocalDateTime dispatchDate;

    private DispatchStatus status;

    private String customerName;
    private String customerNameHindi;
    private String brokerName;
    private String brokerNameHindi;

    private String productName;
}
