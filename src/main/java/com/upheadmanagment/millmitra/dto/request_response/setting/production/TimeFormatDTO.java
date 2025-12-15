/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.production;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.time.LocalTime;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TimeFormatDTO extends BaseDTO {
    @JsonFormat(pattern = "hh:mm a")
    private LocalTime fromHour;
    @JsonFormat(pattern = "hh:mm a")
    private LocalTime toHour;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalTime fromHourInput;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalTime toHourInput;
}
