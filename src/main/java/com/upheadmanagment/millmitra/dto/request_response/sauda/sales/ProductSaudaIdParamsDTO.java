/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class ProductSaudaIdParamsDTO extends BaseDTO {

    private String prefix;
    private SuffixFiledType randomValue;
    private SuffixFiledType suffix;
    private Separator fieldSeparator;
    private Long suffixLength;
    private Long valueLength;
    private String lastSuffixSequence;

}
