/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.transport;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.TransporterDTO;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TransportSaudaDTO extends BaseDTO {

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long transportRequestId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String transportRequirementId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long transporterId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String whatsappNumber;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private TransporterDTO transporter;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private TransportRequestDTO transportRequest;

    private List<String> truckNumber;
    private int truckCount;
    private Boolean saudaTermAdvancePayment;
    private BigDecimal saudaTermAdvancePaymentAmount;

    private ResponseStatus transporterStatus;
    private BigDecimal transporterRequestFreightRate;

    private ResponseStatus officerStatus;
    private BigDecimal officerRequestFreightRate;

    private Long officerId;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime officerResponseTime;

    private boolean isNegotiated;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal totalAmount;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime lastPaymentDate;
    private BigDecimal balance;
    private String remarks;
    private boolean TDS;
}
