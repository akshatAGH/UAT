/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BhaavBookDTO extends BaseDTO {
    private BigDecimal price;
    private BigDecimal quantity;
    private Long trucks;
    private String deliveryDate;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long state;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateName;
    private boolean isActive;
    private String requestType;
    private ArrayList<Long> merchantIds;
}
