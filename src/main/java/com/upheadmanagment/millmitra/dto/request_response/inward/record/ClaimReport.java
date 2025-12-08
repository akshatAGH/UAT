/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.record;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;

import java.time.LocalDateTime;

/**
 * ClaimReport
 *
 * @author SUNIT MAL
 * @since 01-08-25
 */
public record ClaimReport(
        Long inboundId,
        String partyName,
        String vehicleNumber,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss.SSS")
        LocalDateTime createdAt,
        SaudaStatus saudaStatus,
        ClaimInformation claimInformation
) {

    public record ClaimInformation(
            String moistureClaimAmount,
            String hectorLiterClaimAmount,
            String refractionClaimAmount,
            String glutenClaimAmount,
            String sedimentationValueClaimAmount,
            String dankiDamageAcceptedAmount,
            String rezaAcceptedAmount,
            String mixedBagsAcceptedAmount,
            String plasticBagsAcceptedAmount,
            String wetBagsAcceptedAmount,
            String acceptedAmount,
            String driverClaimAmount
    ) {

    }
}
