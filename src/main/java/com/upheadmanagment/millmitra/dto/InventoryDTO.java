/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.enums.InventoryEnums;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InventoryDTO extends BaseDTO {
    @Builder.Default
    private String name = "N/A";
    @Builder.Default
    private String nameHindi = "N/A";
    @Builder.Default
    private String category = "N/A";
    @Builder.Default
    private String categoryHindi = "N/A";
    @Builder.Default
    private String productSpecs = "N/A";
    @Builder.Default
    private String productSpecsHindi = "N/A";
    private List<String> make;
    private List<String> makeHindi;
    @Builder.Default
    private String stockKeepingUnit = "N/A";
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal stockQuantity;
    private InventoryEnums.QuantityType quantityType;
}

