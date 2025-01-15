/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class DeliveryLogDTO extends BaseDTO {
    private Long dispatchDeliveryId;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal freightAmount;
    private BigDecimal deliveryQuantityPerQuintal;
    private BigDecimal deliveryQuantityPerBag;
    private BigDecimal vehicleNumber;


}
