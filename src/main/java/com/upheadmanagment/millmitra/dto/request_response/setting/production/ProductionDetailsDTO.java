/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.production;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.record.CollectProductionProduct;
import com.upheadmanagment.millmitra.dto.request_response.production.ProductionLineDTO;
import com.upheadmanagment.millmitra.enums.production.Shift;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class ProductionDetailsDTO extends BaseDTO {
    @RequireField(message = "Shift is required")
    private Shift shift;
    @RequireField(message = "Time Frame is required")
    private String timeFormat;
    private String remarks;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<ProductDTO> product;

    private List<CollectProductionProduct> productionDetails;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<ProductionLineDTO> productionLine;
    
    private Long productionId;
    private Long millId;
    @RequireField(message = "Shift Id is required")
    private String shiftId;
    private boolean downTime;
}
