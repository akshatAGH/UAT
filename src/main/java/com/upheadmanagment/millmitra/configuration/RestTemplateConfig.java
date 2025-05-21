/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.interceptor.RestTemplateInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration class for creating a RestTemplate bean with a custom interceptor.
 * This RestTemplate is used for making HTTP requests to the WhatsApp API.
 */
@Configuration
public class RestTemplateConfig {

    /**
     * Creates a RestTemplate bean with a custom interceptor for WhatsApp API requests.
     *
     * @param restTemplateInterceptor the interceptor to be used
     * @return a RestTemplate instance with the specified interceptor
     */
    @Bean
    @Qualifier("whatsAppTemplate")
    public RestTemplate restTemplate(RestTemplateInterceptor restTemplateInterceptor) {
        RestTemplate restTemplate = new RestTemplate();

        List<ClientHttpRequestInterceptor> interceptors = new ArrayList<>();
        interceptors.add(restTemplateInterceptor);
        restTemplate.setInterceptors(interceptors);

        return restTemplate;
    }
}