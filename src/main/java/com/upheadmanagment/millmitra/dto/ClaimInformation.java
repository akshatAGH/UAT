/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.upheadmanagment.millmitra.dto.records.DynamicRecord;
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
    List<DynamicRecord> intermediateQualityCheckClaim;
    List<DynamicRecord> weightShortageClaim;
    List<DynamicRecord> unloadingReportClaim;
    List<DynamicRecord> lateArrivalClaim;
}
