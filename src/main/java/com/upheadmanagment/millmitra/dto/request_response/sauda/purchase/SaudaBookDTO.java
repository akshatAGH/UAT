/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.purchase;


import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SaudaBookDTO extends BaseDTO {


    private String saudaId;
    private Long bhaavResponseId;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long bhaavId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BhaavBookDTO bhaav;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal quantity;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long brokerId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BrokerDTO broker;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long partyId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private PartyDto party;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long validateBy;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO validateUser;

    private int truck;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal price;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    @JsonAlias("deliveryDate")
    private LocalDateTime expectedDeliveryDate;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO state;

    private SaudaStatus status;
    private int truckDelivered;
    private int truckInParking;

    // Request helper fields for deal edit API using existing DTO.
    private Long saudaBookId;
    @JsonAlias("officerNegotiatedPrice")
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal dealPrice;
    @JsonAlias("officerNegotiatedTruck")
    private Integer truckCount;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal negotiatedPrice;
    private Integer negotiatedTruckCount;

    private SaudaTermDTO saudaTerm;

    /**
     * Optional free-text reason/note to record alongside a price change via editDeal.
     * Stored in {@link com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaPriceHistory#getRemarks()}.
     */
    private String remarks;

    /**
     * {@code true} when this sauda has been modified via the editDeal API.
     * Rendered as an "Edited" badge in the bhaav-book / sauda list UI.
     */
    private boolean edited;
}
