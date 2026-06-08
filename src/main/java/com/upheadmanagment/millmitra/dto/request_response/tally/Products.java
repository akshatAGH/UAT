/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Products {
    private String productName;
    private BigDecimal productPrice;
    private BigDecimal packets;
    private BigDecimal productQuantity;
    private String productGoDown;
    private String productSalesAccount;
    private long batchNumber;
    private String manufactureDate;
    private String productBhaav;
    private BigDecimal productGst;
    private BigDecimal freightCharges;
    private BigDecimal additionalCharges;
}
