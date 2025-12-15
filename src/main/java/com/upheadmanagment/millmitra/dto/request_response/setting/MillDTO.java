/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MillDTO extends BaseDTO {

    @RequireField(message = "Mill Name is required")
    private String millName;
    @RequireField(message = "Mill Name Hindi is required")
    private String millNameHindi;
    @RequireField(message = "Mill Address is required")
    private String millAddress;
    @RequireField(message = "Mill Address Hindi is required")
    private String millAddressHindi;
    @RequireField(message = "Mill City is required")
    private String millCity;
    @RequireField(message = "Mill City Hindi is required")
    private String millCityHindi;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @RequireField(message = "Mill State is required")
    private Long millState;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO state;

    private int totalProductionLine;

}
