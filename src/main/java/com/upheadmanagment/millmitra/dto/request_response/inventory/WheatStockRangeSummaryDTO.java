/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.request_response.production.ReprocessingDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WheatStockRangeSummaryDTO {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate fromDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate toDate;

    /** Wheat stock entries for each day within the requested date range. */
    private List<WheatStockEntityDTO> wheatStock;

    /** Product stock snapshots grouped per product for [fromDate, toDate]. */
    private List<ProductStockRangeDTO> productStocks;

    /** All reprocessing records created within the date range. */
    private List<ReprocessingDTO> reprocessing;

    /** Daily hessian / jute bag stock derived from unloading reports in the range. */
    private List<BagStockRangeDayDTO> hessianBag;

    /** Daily HDPE / plastic bag stock derived from unloading reports in the range. */
    private List<BagStockRangeDayDTO> hdpeBag;
}

