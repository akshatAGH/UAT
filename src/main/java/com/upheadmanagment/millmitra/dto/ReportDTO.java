/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReportDTO {

    private List<SaudaBookDTO> saudaBookReport;
    private List<ProductSaudaResponseDTO> productResponseReport;
    private List<InboundingDTO> inboundDetailsReport;
    private List<ShipmentDTO> shipmentReport;

    private int totalTrucks;
    private BigDecimal totalQuantity;

     /*
     * private List<SaudaBookDTO> saudaBookReport;
     * private List<ShipmentDTO> shipmentReport;
     *
     * Note:
     * shipment collect base on inbound not PAYMENT_COMPLETED or UNLOADING_COMPLETE or CLOSED,
     * Group : 1st group base on saudaBook & 2nd group base on date
     *  {[{"date": yyyy-mm-dd, "information" : [{sauda:SaudaBookDTO, shipment:List<ShipmentDTO>},...]}, ...]}
     * */

}
