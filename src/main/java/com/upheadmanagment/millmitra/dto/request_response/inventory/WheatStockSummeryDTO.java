/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.upheadmanagment.millmitra.dto.request_response.production.ReprocessingDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WheatStockSummeryDTO {

    private WheatStockEntityDTO wheatStock;
    private List<StockStatementDTO> productStocks;
    private List<ReprocessingDTO> reprocessing;
    private long hessianBag;
    private long hdpeBag;
}
