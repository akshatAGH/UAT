/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GodownDTO extends BaseDTO {
    private String name;
    private String nameHindi;
    private String code;
    private String location;
    private String locationHindi;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal capacity;
    private String capacityUnit;
    private String description;
    private String descriptionHindi;
    private String contactPerson;
    private String contactNumber;
    private Boolean isActive;
}

