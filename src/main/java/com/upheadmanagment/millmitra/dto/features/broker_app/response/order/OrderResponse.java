/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.order;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.RetailerDto;
import com.upheadmanagment.millmitra.enums.features.OrderStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderResponse extends BaseDTO {
    private Long id;
    private String orderNumber;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate orderDate;
    private BigDecimal orderValue;
    private OrderStatus orderStatus;
    private Long distributorId;
    private Long retailerId;
    private Long visitId;
    private boolean edited;
    private CustomerDto distributor;
    private RetailerDto retailer;
    private List<CategorySummaryResponse> categorySummaries;

    public record CategorySummaryResponse(
            String categoryName,
            List<ProductWiseInfoResponse> products
    ) {
    }
}