/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for geo-tagging Request
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeotaggingRequest {
    private Long id;
    private String latitude;
    private String longitude;
    private List<String> imageUrls;
}

