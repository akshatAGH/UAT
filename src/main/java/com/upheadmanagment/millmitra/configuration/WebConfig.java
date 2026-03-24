/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.telemetry.interceptor.TelemetryHandlerInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web configuration class for the application.
 * It configures resource handlers for serving static resources.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final TelemetryHandlerInterceptor telemetryHandlerInterceptor;

    /**
     * This method adds resource handlers to serve static resources from the specified locations.
     * It maps requests to "/media/**" to the "classpath:/static/media/" location.
     *
     * @param registry the resource handler registry
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/media/**")
                .addResourceLocations("classpath:/static/media/");
    }

    /**
     * Register the telemetry interceptor so pre-method errors (e.g. parameter
     * type-conversion failures) are also captured in feature_usage_logs.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(telemetryHandlerInterceptor)
                .addPathPatterns("/api/**");
    }
}