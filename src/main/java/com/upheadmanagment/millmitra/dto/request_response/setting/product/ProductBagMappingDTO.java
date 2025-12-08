/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.product;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductBagMappingDTO extends BaseDTO {

    private ProductDTO product;

    private BigDecimal bagWeight;
    private boolean internalBrand;
    private String productSKU;
    private String productSKUHindi;
    private String tallyItemName;
    private String tallySalesAccountName;
}
