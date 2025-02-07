/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.enums.InventoryEnums;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InventoryDTO extends BaseDTO {
    private String name;
    private String category;
    private String productSpecs;
    private List<String> make;
    private String stockKeepingUnit;
    private BigDecimal stockQuantity;
    private InventoryEnums.QuantityType quantityType;
}

