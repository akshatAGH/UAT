/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.InwardWeight;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.inward.UnloadingReport;
import com.upheadmanagment.millmitra.entity.inward.qc.QCClaim;

public record InboundInfoWithClaim(
        InboundDetails inboundDetails,
        Shipment shipment,
        QCClaim qcClaim,
        InwardWeight inwardWeight,
        UnloadingReport unloadingReport
) {
    public InboundInfoWithClaim(
            InboundDetails inboundDetails,
            Shipment shipment,
            QCClaim qcClaim,
            InwardWeight inwardWeight,
            UnloadingReport unloadingReport
    ) {
        this.inboundDetails = inboundDetails;
        this.shipment = shipment;
        this.qcClaim = qcClaim;
        this.inwardWeight = inwardWeight;
        this.unloadingReport = unloadingReport;
    }
}
