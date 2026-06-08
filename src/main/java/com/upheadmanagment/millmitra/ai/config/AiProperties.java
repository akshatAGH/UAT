/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI settings bound from {@code millmitra.ai.*} in {@code application.properties}
 * (or profile-specific {@code application-{profile}.properties}).
 */
@Data
@ConfigurationProperties(prefix = "millmitra.ai")
public class AiProperties {

    /**
     * Fallbacks match application.properties when a key is absent.
     */
    private String openaiApiKey;
    private String model = "gpt-4o-mini";
    private long maxCompletionTokens = 4096;
    private int maxToolRounds = 8;

    public boolean isConfigured() {
        return openaiApiKey != null && !openaiApiKey.isBlank();
    }
}
