/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PriceBookDTO extends BaseDTO {
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateName;

    @RequireField(message = "Price is required")
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal price;

    @RequireField(message = "truckPrice is required")
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal truckPrice;
}
