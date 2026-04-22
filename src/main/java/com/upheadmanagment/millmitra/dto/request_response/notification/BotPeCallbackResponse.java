/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.notification;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/**
 * BotPeCallbackResponse – standardised response MillMitra returns to BotPe
 * after BotPe calls back with an interaction ID.
 *
 * <p>All existing data is preserved inside {@code data}; the top-level fields
 * follow the MillMitra ↔ BotPe Integration Flow Document.</p>
 */
public record BotPeCallbackResponse(
        String id,
        UserInfo user,
        String form_type,
        List<String> fields,
        double rate_range_percent,
        long expiry,
        @JsonInclude(JsonInclude.Include.NON_NULL) Integer step,
        Map<String, Object> data
) {
    /**
     * Lightweight user descriptor embedded in every callback response.
     */
    public record UserInfo(String username, String mobile) {
    }
}

