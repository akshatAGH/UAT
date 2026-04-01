/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices.record;

import java.math.BigDecimal;

public record ExMillPriceDetails(
        Long millId,
        Long exMillPriceId,
        Long productBagMappingId,
        String productSku,
        String productSkuHindi,
        BigDecimal pricePerQuintal,
        BigDecimal pricePerBag,
        BigDecimal extraction,
        BigDecimal bargain,
        BigDecimal freight,
        BigDecimal gst,
        BigDecimal weightPerUnit,
        BigDecimal noPerUnit
) {
}
