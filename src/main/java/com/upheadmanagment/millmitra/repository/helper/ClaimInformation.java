/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import com.upheadmanagment.millmitra.entity.*;

public record ClaimInformation(
        InboundDetails inboundDetails,
        Shipment shipment,
        QCClaim qcClaim,
        InwardWeight inwardWeight,
        UnloadingReport unloadingReport
) {
}
