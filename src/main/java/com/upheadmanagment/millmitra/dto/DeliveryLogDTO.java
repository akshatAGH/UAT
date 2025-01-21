/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class DeliveryLogDTO extends BaseDTO {
    private Long dispatchDeliveryId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long productId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Products product;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal quantity;

    private List<DispatchProductsRecordDTO> dispatchProducts;

    private String truckName;
    private LocalTime inTime;
    private LocalTime outTime;
}
