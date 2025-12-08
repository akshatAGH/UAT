/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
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
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.enums.global.MassageStatus;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class BhaavResponseDTO extends BaseDTO {

    private Long bhaavBookId;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal quantity;
    private Long brokerId;
    private Long partyId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BrokerDTO broker;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private PartyDto party;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String whatsappNumber;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long state;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String selectedState;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private int trucks;

    private String brokerStatus;

    private String approveStatus;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal basePrice;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal brokerRequestPrice;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal officerNegotiatedPrice;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal latestResponsePrice;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal priceBookBasePrice;

    private int targetTruck;

    private int brokerRequestTruck;

    private int officerNegotiatedTruck;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime responseTimeStamps;

    private Long responseBy;

    private boolean inNegotiationProcess;

    private MassageStatus sendMassageStatus;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime deliveryDate;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<MillDTO> mill;

    private boolean isNegotiationCommit;

    private SaudaTermDTO saudaTerm;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String saudaId;
}
