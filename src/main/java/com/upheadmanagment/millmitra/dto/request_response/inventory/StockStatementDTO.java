/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import lombok.*;

import java.math.BigDecimal;

/**
 * StockStatementDTO - DTO for final product stock management
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockStatementDTO extends BaseDTO {
    
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductBagMappingDTO productBagMapping;
    
    private Long productBagMappingId;
    
    private BigDecimal opening;
    private BigDecimal production;
    private BigDecimal repackagingIn;
    private BigDecimal dispatch;
    private BigDecimal adjustment;
    
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal closing;
    
    // Display fields
    private String productName;
    private String productSKU;
}
