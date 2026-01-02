/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.enums.features.VisitPartyType;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for Visit Response
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VisitResponse extends BaseDTO {
    private Long id;
    private Long userId;
    private Long visitTo;
    private VisitPartyType visitToType;
    private String visitLocation;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime visitStart;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime visitEnd;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime reVisitDate;
    private VisitStatus visitStatus;
    //geo tagging
    private String latitude;
    private String longitude;
    private List<String> imageUrls;

    // details about the visited party (retailer or distributor). nullable
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private PartyDto visitToDetails;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO user;
}
