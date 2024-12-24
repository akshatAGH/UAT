/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class SaudaBookDTO extends BaseDTO{


    private String saudaId;
    private Long saudaResponseId;
    private Long bhaavId;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal quantity;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long brokerId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BrokerDTO broker;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long validateBy;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO validateByUser;

    private int truck;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal price;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS",timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String state;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateDTO;

    private SaudaStatus status;
    private int truckDelivered;
}
