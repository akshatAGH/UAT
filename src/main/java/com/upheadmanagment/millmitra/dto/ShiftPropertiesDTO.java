/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.enums.Shift;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShiftPropertiesDTO extends BaseDTO {
    private Shift shift;
    private int fromHour;
    private int toHour;
    private boolean statingShift;
    private String formHourMeridiem;
    private String toHourMeridiem;
}
