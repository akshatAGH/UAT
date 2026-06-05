/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.upheadmanagment.millmitra.enums.features.VisitPartyType;
import com.upheadmanagment.millmitra.enums.features.VisitStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for Visit Request
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VisitRequest {
    private Long id;                 // REQUIRED for Visit End / Revisit
    private Long visitTo;
    private Long userId;
    private VisitPartyType visitToType;
    private String visitLocation;
    private LocalDateTime visitStart;
    private LocalDateTime visitEnd;
    private LocalDateTime reVisitDate;
    private VisitStatus visitStatus;
    //geo tagging
    private Double latitude;
    private Double longitude;
    private List<String> imageUrls;
    private Long routeId;

    @JsonSetter("long")
    @JsonAlias("longitude")
    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    @JsonSetter("lng")
    public void setLatitudeFromLng(Double latitude) {
        this.latitude = latitude;
    }

    @JsonSetter("img")
    public void setImageUrlsFromImg(List<String> imageUrls) {
        this.imageUrls = imageUrls;
    }
}

