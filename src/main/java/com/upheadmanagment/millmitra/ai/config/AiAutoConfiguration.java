/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.ai.config;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.upheadmanagment.millmitra.core.ConditionalOnFeature;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnFeature(AiFeatureKeys.CHAT_ENABLED)
@EnableConfigurationProperties(AiProperties.class)
public class AiAutoConfiguration {

    @Bean
    OpenAIClient openAIClient(AiProperties aiProperties) {
        return OpenAIOkHttpClient.builder()
                .apiKey(aiProperties.getOpenaiApiKey())
                .build();
    }
}
