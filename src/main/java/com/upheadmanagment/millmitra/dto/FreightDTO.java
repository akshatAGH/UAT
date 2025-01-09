/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FreightDTO extends BaseDTO{

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal amount;
    @JsonProperty(access =JsonProperty.Access.READ_ONLY )
    private StateDTO state;
}





