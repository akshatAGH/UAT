/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.telemetry.filter.FeatureTrackingFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Spring configuration for the telemetry sub-system.
 *
 * <h3>Responsibilities</h3>
 * <ul>
 *   <li>Defines the dedicated {@code telemetryExecutor} thread pool used by
 *       {@link com.upheadmanagment.millmitra.telemetry.service.TelemetryService}.</li>
 *   <li>Registers {@link FeatureTrackingFilter} with the correct servlet filter order
 *       (after Spring Security, before dispatcher servlet logic).</li>
 * </ul>
 *
 * <p>{@code @EnableAsync} and {@code @EnableScheduling} are already declared on
 * {@code MillMitraApplication} and do not need to be repeated here.</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Configuration
public class TelemetryConfig {

    /**
     * Dedicated thread pool for asynchronous telemetry persistence.
     *
     * <p>Telemetry work is isolated from the main {@code asyncExecutor} so that a
     * transient DB slowness in log writing never delays business-critical async tasks.</p>
     *
     * <ul>
     *   <li>Core pool  : 5 threads (always alive)</li>
     *   <li>Max pool   : 10 threads (burst capacity)</li>
     *   <li>Queue      : 100 tasks  (back-pressure buffer)</li>
     * </ul>
     */
    @Bean(name = "telemetryExecutor")
    public Executor telemetryExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("telemetry-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    /**
     * Registers {@link FeatureTrackingFilter} as a servlet filter.
     *
     * <p>Order is set to {@code LOWEST_PRECEDENCE - 10} so this filter runs after
     * Spring Security's filter chain (which populates the {@code SecurityContext})
     * but before the DispatcherServlet hands the request to a controller.</p>
     */
    @Bean
    public FilterRegistrationBean<FeatureTrackingFilter> featureTrackingFilterRegistration() {
        FilterRegistrationBean<FeatureTrackingFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new FeatureTrackingFilter());
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.LOWEST_PRECEDENCE - 10);
        registration.setName("featureTrackingFilter");
        return registration;
    }
}

