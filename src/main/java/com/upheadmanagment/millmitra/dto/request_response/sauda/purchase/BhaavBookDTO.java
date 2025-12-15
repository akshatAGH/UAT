/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BhaavBookDTO extends BaseDTO {
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal price;
    private int trucks;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long state;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateName;
    private Boolean active;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String requestType;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<Long> brokerIds;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<Long> partyIds;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<Long> segmentIds;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> millIds;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<MillDTO> mills;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean draft;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean approved;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal priceBookBasePrice;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private UserDTO createdUser;

    private int negotiationCount;
}
