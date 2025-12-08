/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production.record;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ConsumptionContain(

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate date,
        BigDecimal opening,
        BigDecimal received,
        BigDecimal used,
        BigDecimal palti,
        BigDecimal closing
) {
}
