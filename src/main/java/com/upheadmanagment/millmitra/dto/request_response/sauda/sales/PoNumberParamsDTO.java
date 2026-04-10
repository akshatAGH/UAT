/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.global.Separator;
import lombok.*;

/**
 * PoNumberParamsDTO – DTO for {@link com.upheadmanagment.millmitra.entity.settings.sales.PoNumberParams}.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class PoNumberParamsDTO extends BaseDTO {

    /**
     * Optional prefix before the date segment.
     */
    private String prefix;

    /**
     * Separator between date and sequence.
     */
    private Separator fieldSeparator;

    /**
     * Number of digits for the sequential part.
     */
    private Long sequenceLength;

    /**
     * Last generated suffix sequence (read-only; managed by system).
     */
    private String lastSuffixSequence;
}

