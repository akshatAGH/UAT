/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.enums.Shift;
import lombok.*;

import java.time.LocalTime;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShiftPropertiesDTO extends BaseDTO {
    private Shift shift;
    @JsonFormat(pattern = "hh a")
    private LocalTime fromHour;
    @JsonFormat(pattern = "hh a")
    private LocalTime toHour;
    private boolean statingShift;
}
