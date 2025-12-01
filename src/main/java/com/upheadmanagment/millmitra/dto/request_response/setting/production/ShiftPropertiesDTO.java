/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.production;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.production.Shift;
import lombok.*;

import java.time.LocalTime;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShiftPropertiesDTO extends BaseDTO {
    private Shift shift;
    @JsonFormat(pattern = "HH:mm:ss", timezone = "Asia/Kolkata")
    private LocalTime fromHour;
    @JsonFormat(pattern = "HH:mm:ss", timezone = "Asia/Kolkata")
    private LocalTime toHour;
    private boolean statingShift;
    @JsonFormat(pattern = "hh:mm a")
    private LocalTime fromHourDisplay;
    @JsonFormat(pattern = "hh:mm a")
    private LocalTime toHourDisplay;
}
