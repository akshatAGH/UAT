/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production.record;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;

import java.math.BigDecimal;

public record SmallPackingRecord(
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        Long productId,
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        ProductBagMappingDTO product,
        Double bagWeight,
        BigDecimal opening,
        BigDecimal closing,
        BigDecimal production,
        BigDecimal delivery
) {
}
