/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
// if any null value replace with 0
public class InventoryStockReportDTO extends BaseDTO {
    private Long inventoryId;
    private InventoryDTO inventory;
    private List<Long> millIds;
    private BigDecimal openingStock;
    private BigDecimal receivedStock;
    private BigDecimal issuedStock;
    private BigDecimal paltiStock;
    private BigDecimal productionStock;
    private BigDecimal unusedStock;
    private BigDecimal shortageStock;
    private BigDecimal excessStock;
}
