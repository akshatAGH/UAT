/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InventoryStockReportEntryDTO extends BaseDTO {
    private BigDecimal openingStock;
    private BigDecimal receivedStock;
    private BigDecimal issuedStock;
    private BigDecimal paltiStock;
    private BigDecimal productionStock;
    private BigDecimal unusedStock;
    private BigDecimal shortageStock;
    private BigDecimal excessStock;
}
