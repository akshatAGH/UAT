/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MonthlyConsumptionReportEntryDTO {
    private String month;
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
}
