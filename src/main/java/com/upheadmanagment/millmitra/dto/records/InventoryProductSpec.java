/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.records;

import com.upheadmanagment.millmitra.enums.InventoryEnums;

import java.math.BigDecimal;
import java.util.List;

public record InventoryProductSpec(
        String name,
        String stockKeepingUnit,
        InventoryEnums.QuantityType quantityType,
        List<String> makes,
        BigDecimal quantity
) {
}
