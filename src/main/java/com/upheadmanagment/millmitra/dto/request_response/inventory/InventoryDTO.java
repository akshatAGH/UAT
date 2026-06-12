/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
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
    private String name = "";
    private String nameHindi = "";
    private String category = "";
    private String categoryHindi = "";
    private String productSpecs = "";
    private String productSpecsHindi = "";
    private List<String> make;
    private List<String> makeHindi;
    private String stockKeepingUnit = "";
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal stockQuantity;
    private InventoryEnums.QuantityType quantityType;

    /**
     * HSN (Harmonised System of Nomenclature) code. Defaults to 1000001 if not provided.
     */
    private String hsnCode = "1000001";

    /**
     * Tally stock-item name for this inventory.
     */
    private String tallyItemName;

    /**
     * Tally purchase ledger account for this inventory.
     */
    private String tallyPurchaseAccountName;

    /**
     * Mill ID for scoping stock quantity during batch creation.
     */
    private Long millId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<InventoryRequestDTO> storeRequests;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<InventoryRequestDTO> consumeRequests;
}

