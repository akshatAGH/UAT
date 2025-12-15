/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FreightDTO extends BaseDTO {

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @RequireField(message = "Region is required")
    private Long regionId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @RequireField(message = "Mill is required")
    private Long millId;
    private BigDecimal amountPerQuintal;
    private BigDecimal amountPerBag;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private RegionDTO region;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private MillDTO mill;
}





