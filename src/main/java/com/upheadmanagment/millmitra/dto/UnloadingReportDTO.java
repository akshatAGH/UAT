/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UnloadingReportDTO extends BaseDTO {

    @JsonInclude(value = ALWAYS)
    private String juteQuality1;

    @JsonInclude(value = ALWAYS)
    private String juteQuality2;

    @JsonInclude(value = ALWAYS)
    private String juteQuality3;

    @JsonInclude(value = ALWAYS)
    private String dankiDamage;

    @JsonInclude(value = ALWAYS)
    private String plastic;

    @JsonInclude(value = ALWAYS)
    private String reza;

    @JsonInclude(value = ALWAYS)
    private String mixedBags;

    @JsonInclude(value = ALWAYS)
    private String totalBags;
}
