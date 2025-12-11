/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.product;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductCategories extends BaseDTO {
    private String productName;
    private String productNameHindi;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean internalBrand;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean chakkiProduct;
}