/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SaudaDealEditDTO {

    private Long bhaavResponseId;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal dealPrice;

    private Integer truckCount;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal quantity;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal negotiatedPrice;

    private Integer negotiatedTruckCount;

    private SaudaTermDTO saudaTerm;
}

