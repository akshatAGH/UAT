/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sync;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request DTO for the weight sync endpoint.
 * Either {@code grossWeight} or {@code tareWeight} (or both) can be present in a single push.
 *
 * <p>Example payloads:
 * <pre>
 *   { "truckNumber": "UP34Y7651", "grossWeight": 1352321, "timestamp": "2025-11-20T13:19:40" }
 *   { "truckNumber": "UP34Y7651", "tareWeight": 21321,    "timestamp": "2025-11-20T13:19:40" }
 * </pre>
 *
 * @author SUNIT MAL
 * @since 11-03-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class WeightSyncRequest {

    private String truckNumber;

    private BigDecimal grossWeight;

    private BigDecimal tareWeight;

    private LocalDateTime timestamp;
}

