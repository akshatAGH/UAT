/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.record;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InboundUpdateRequest(
        Long id,
        BigDecimal freight,
        BigDecimal unloadingCharge,
        BigDecimal finalWeight,
        BigDecimal less,
        BigDecimal additionalDeduction,
        Boolean tdsApplicable,
        String accountName,
        String accountNumber,
        String ifscCode,
        String bankName,
        String bankBranch,
        String bankAddress,

        BigDecimal finalMoisture,
        BigDecimal finalRefraction,
        BigDecimal moistureDeduction,
        BigDecimal reflectionDeduction,
        BigDecimal rtgsAmount,
        BigDecimal rateDifference,

        String biltyNo,
        String deliveryDestination,
        String form9R,
        String form5R,
        LocalDateTime form9RDate,
        LocalDateTime form5RDate,
        List<String> inwardDocuments
) {
}
