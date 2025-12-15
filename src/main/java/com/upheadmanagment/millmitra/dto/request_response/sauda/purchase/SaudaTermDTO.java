/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.purchase;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import lombok.*;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class SaudaTermDTO extends BaseDTO {
    private SaudaTermEnums.Weightment weightment;
    private SaudaTermEnums.FinalWeightment finalWeightment;
    private SaudaTermEnums.PaymentTerm paymentTerm;
    private SaudaTermEnums.Packing packing;
    private SaudaTermEnums.Freight freight;
    private BigDecimal saudaRetention;
}
