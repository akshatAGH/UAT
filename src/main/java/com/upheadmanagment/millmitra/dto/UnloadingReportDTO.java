/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.records.QCAmount;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UnloadingReportDTO extends BaseDTO {

    private Long juteQuality1;
    private Long juteQuality2;
    private Long juteQuality3;
    private Long dankiDamage;
    private Long reza;
    private Long mixedBags;
    private Long plasticBags;
    private Long totalBags;

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private List<QCAmount> suggestedAmounts;

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private Boolean isClaimed; // True if the Shipping bags > UnloadingReport totalBags :: shortage. If totalBags null, then no changes.

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private Long bagDifference; // Shipping bags - UnloadingReport totalBags. If totalBags null then no changes.
}
