/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.sales.MillType;
import com.upheadmanagment.millmitra.enums.sales.RealizationName;
import lombok.*;

import java.math.BigDecimal;

/**
 * DTO for Realization operations.
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RealizationDTO extends BaseDTO {

    /**
     * Mill ID for which this realization is configured.
     */
    private Long millId;

    /**
     * Name of the realization.
     */
    private RealizationName name;

    /**
     * Type of mill (FLOUR_MILL, PESA_MILL, COMMON).
     */
    private MillType type;

    /**
     * Value for the realization.
     */
    private BigDecimal value;

    /**
     * Parameter value for the realization.
     */
    private BigDecimal paramValue;
}

