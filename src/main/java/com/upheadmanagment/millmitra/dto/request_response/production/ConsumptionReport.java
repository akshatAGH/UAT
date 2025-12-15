/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.production;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsumptionReport {
    private InventoryDTO inventory;
    private List<Long> millIds = new ArrayList<>();
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal openingStock;
    private BigDecimal receivedStock;
    private BigDecimal issuedStock;
    private BigDecimal paltiStock;
    private BigDecimal productionStock;
    private BigDecimal unusedStock;
    private BigDecimal shortageStock;
    private BigDecimal excessStock;
    private BigDecimal closingStock;


    public void add(ConsumptionReport item) {
        if (item.getInventory() != null) {
            this.inventory = item.getInventory();
        }

        if (item.getMillIds() != null) {
            if (this.millIds == null) {
                this.millIds = new ArrayList<>(item.getMillIds());
            } else {
                this.millIds.addAll(item.getMillIds());
            }
        }

        this.openingStock = safeAdd(this.openingStock, item.getOpeningStock());
        this.receivedStock = safeAdd(this.receivedStock, item.getReceivedStock());
        this.issuedStock = safeAdd(this.issuedStock, item.getIssuedStock());
        this.paltiStock = safeAdd(this.paltiStock, item.getPaltiStock());
        this.productionStock = safeAdd(this.productionStock, item.getProductionStock());
        this.unusedStock = safeAdd(this.unusedStock, item.getUnusedStock());
        this.shortageStock = safeAdd(this.shortageStock, item.getShortageStock());
        this.excessStock = safeAdd(this.excessStock, item.getExcessStock());
        this.closingStock = safeAdd(this.closingStock, this.calculateClosingStock(item));
    }

    private BigDecimal safeAdd(BigDecimal a, BigDecimal b) {
        return Objects.requireNonNullElse(a, BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(b, BigDecimal.ZERO));
    }

    private BigDecimal calculateClosingStock(ConsumptionReport item) {
        return Objects.requireNonNullElse(item.getOpeningStock(), BigDecimal.ZERO).add(Objects.requireNonNullElse(item.getReceivedStock(), BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(item.getIssuedStock(), BigDecimal.ZERO)).subtract(Objects.requireNonNullElse(item.getPaltiStock(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(item.getUnusedStock(), BigDecimal.ZERO)).add(Objects.requireNonNullElse(item.getExcessStock(), BigDecimal.ZERO));
    }
}
