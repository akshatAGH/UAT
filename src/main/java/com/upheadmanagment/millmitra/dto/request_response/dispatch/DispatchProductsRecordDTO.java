/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.dispatch;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class DispatchProductsRecordDTO extends BaseDTO {
    private ProductBagMappingDTO product;
    private Long productId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String productName;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal quantity;
    /** Auto-calculated from {@code quantity} (bags) via SalesSaudaHelper. Always populated on save. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal quantityInQuintal;
    private boolean partialDispatch;
}
