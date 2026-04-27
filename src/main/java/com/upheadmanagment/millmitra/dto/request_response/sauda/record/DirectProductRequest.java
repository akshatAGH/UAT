/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.record;

import java.math.BigDecimal;

public record DirectProductRequest(
        Long id,
        Long outsourceMainProductId,
        BigDecimal quantityPerUnit,
        BigDecimal quantityPerBag,
        BigDecimal productUnitPrice,
        BigDecimal freightAmount,
        BigDecimal additionalAmount
) {
}
