/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Top-level entry in the {@code /summary} response — one object per user.
 * Features used by that user on the requested date are nested inside.
 *
 * @author Uphead Management
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryDTO {

    /** Null for unauthenticated / anonymous callers. */
    private Long userId;

    /** First + Last name from the users table. "Anonymous" when userId is null. */
    private String userName;

    /** Username / login. Null for anonymous. */
    private String userLogin;

    /** Client IP — populated for every caller (authenticated + anonymous). */
    private String clientIp;

    /** Sum of totalCalls across all features for this user on this date. */
    private long totalCallsAllFeatures;

    /** Per-feature breakdown, ordered by featureName. */
    private List<FeatureStatsDTO> features;
}

