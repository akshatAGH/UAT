/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.order;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.enums.features.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * InvoiceBaseInfo
 *
 * @author SUNIT MAL
 * @since 06-01-26
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceBaseInfo {
    private PaymentStatus overallPaymentStatus;
    private OrderResponse order;
    private List<PaymentResponse> payments;
}


