/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.serializer.ListToJsonConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import lombok.*;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TransporterDTO extends BaseDTO{

    private String name;
    private String nameHindi;
    private String address;
    private String addressHindi;
    private String contactNumber;
    @RequireField(message = "Whatsapp number is required")
    private String whatsappNumber;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long regionId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private RegionDTO region;
    
    private boolean isFavourite;
    private String profileImage;
    private boolean block;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> segmentIds;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<SegmentationDTO> segments;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> allowActions;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean smsSent;

    private TransportSaudaDTO transportSauda;
}
