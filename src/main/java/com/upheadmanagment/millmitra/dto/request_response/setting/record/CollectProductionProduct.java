/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.record;

import java.math.BigDecimal;

public record CollectProductionProduct(
        Long productId,
        Long millId,
        Long productionLineId,
        int bagWeight,
        BigDecimal quantity,
        boolean chakki
) {
}
