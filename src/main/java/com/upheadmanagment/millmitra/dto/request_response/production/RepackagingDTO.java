/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.OutsourceMainProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * RepackagingDTO
 * DTO for capturing repackaged quantity of outsourced products
 * 
 * @author SUNIT MAL
 * @since 13-01-26
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RepackagingDTO extends BaseDTO {

    private OutsourceMainProductDTO outsourceMainProduct;

    private ProductBagMappingDTO fromProductBagMapping;

    private ProductBagMappingDTO toProductBagMapping;

    private BigDecimal mainProductQuantity;
    private BigDecimal repackagedQuantity;
    private BigDecimal inventoryAdjustment;

    private BigDecimal quantity;
    
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime eventTime; // optional: represent the production/repackaging date-time (allows previous-day entries)

    private String outsourceProductName;
    private String repackedProductName;
}