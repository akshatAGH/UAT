/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.claims;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.inward.record.DynamicRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ClaimInformation {
    List<DynamicRecord> initialQualityCheckClaim;
    @JsonProperty("finalQualityCheckClaim")
    List<DynamicRecord> intermediateQualityCheckClaim;
    @JsonProperty("intermediateQualityCheckClaim")
    List<DynamicRecord> finalQualityCheckClaim;
    List<DynamicRecord> weightShortageClaim;
    List<DynamicRecord> unloadingReportClaim;
    List<DynamicRecord> lateArrivalClaim;
}
