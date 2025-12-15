/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.contactmanagement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SegmentationDTO extends BaseDTO {
    private String profilePic;
    private String groupName;
    private String groupNameHindi;
    private String description;
    private String descriptionHindi;

    @RequireField(message = "Please provide ids or blank list")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> ids;

    private boolean partyId;
    private boolean brokerId;
    private boolean customerId;
    private boolean transporterId;
    private boolean favorite;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<PartyDto> party;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<BrokerDTO> broker;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<CustomerDto> customer;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<TransporterDTO> transporter;

    @JsonInclude(value = JsonInclude.Include.NON_NULL)
    private boolean present;
}
