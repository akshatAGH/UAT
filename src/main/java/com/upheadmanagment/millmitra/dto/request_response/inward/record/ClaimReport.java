/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.record;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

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

    @Data
    public static class ClaimInformation {
        private String moistureClaimAmount;
        private String hectorLiterClaimAmount;
        private String refractionClaimAmount;
        private String glutenClaimAmount;
        private String sedimentationValueClaimAmount;
        private String dankiDamageAcceptedAmount;
        private String rezaAcceptedAmount;
        private String mixedBagsAcceptedAmount;
        private String plasticBagsAcceptedAmount;
        private String wetBagsAcceptedAmount;
        private String acceptedAmount;
        private String driverClaimAmount;

        /** Dynamic QC claim fields flattened into the JSON object */
        private final Map<String, Object> dynamicClaims = new LinkedHashMap<>();

        @JsonAnyGetter
        public Map<String, Object> getDynamicClaims() {
            return dynamicClaims;
        }

        public void putDynamic(String key, Object value) {
            dynamicClaims.put(key, value);
        }
    }
}
