/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.challan;

import com.upheadmanagment.millmitra.enums.challan.TruckEntryStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TruckEntryDTO {
    private Long id;
    private Long challanId;
    private String truckNumber;
    private String driverName;
    private String driverPhone;
    private LocalDateTime entryDateTime;
    private BigDecimal grossWeight;
    private BigDecimal tareWeight;
    private BigDecimal netWeight;
    private TruckEntryStatus status;
    private Long dispatcherId;
}
