/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.core.ResourceBundleFeatureSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.env.Environment;

/**
 * Registers the {@link FeatureSource} bean and its backing
 * {@link ResourceBundleMessageSource}, mirroring the exact structure of
 * {@link MessageSourceConfig}.
 *
 * <pre>
 *   MessageSourceConfig                  FeatureSourceConfig
 *   ─────────────────────────────────────────────────────────
 *   messageSource()   →  MessageSource   featureMessageSource() → ResourceBundleMessageSource
 *                                        featureSource()        → FeatureSource
 *
 *   setBasenames("messages")             setBasenames("core")
 *   messages.properties                  core.properties
 *   messages_hi.properties               feature_local.properties
 *   (locale = "hi")                      (locale = "local" = active profile)
 * </pre>
 *
 * <p>{@code featureSource} is the primary bean to inject in services and controllers.
 * {@code featureMessageSource} is kept {@code public} so it can be referenced by
 * other configuration classes if needed.
 *
 * @see MessageSourceConfig
 * @see com.upheadmanagment.millmitra.core.FeatureSource
 */
@Configuration
public class FeatureSourceConfig {

    /**
     * Creates a {@link ResourceBundleMessageSource} for core flags.
     *
     * <p>Uses {@code "feature"} as the base name so Java's {@code ResourceBundle}
     * automatically resolves:
     * <ul>
     *   <li>{@code feature.properties}             – base defaults (all flags OFF)</li>
     *   <li>{@code feature_{profile}.properties}   – profile-specific overrides</li>
     * </ul>
     *
     * <p>Parallel to:
     * <pre>
     *   messageSource.setBasenames("messages");     // → messages.properties + messages_hi.properties
     *   featureMessageSource.setBasenames("feature"); // → feature.properties + feature_shyam.properties
     * </pre>
     *
     * @return configured {@link ResourceBundleMessageSource} for core flags
     */
    @Bean
    public ResourceBundleMessageSource featureMessageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasenames("feature");       // resolves feature*.properties family
        source.setDefaultEncoding("UTF-8");      // consistent with MessageSourceConfig
        source.setUseCodeAsDefaultMessage(false);// throw NoSuchMessageException when key absent
        source.setCacheMillis(300_000);          // 5-minute bundle cache (0 = no cache in dev)
        return source;
    }

    /**
     * Creates the primary {@link FeatureSource} bean.
     *
     * <p>Uses explicit {@code @Bean} wiring (not {@code @Component} on the impl class)
     * so the correct {@code featureMessageSource} is injected unambiguously —
     * avoiding any conflict with the {@code messageSource} bean from
     * {@link MessageSourceConfig}.
     *
     * @param featureMessageSource the source created by {@link #featureMessageSource()}
     * @param environment          used to derive the active-profile locale when none is supplied
     * @return the configured {@link FeatureSource} implementation
     */
    @Bean
    public FeatureSource featureSource(ResourceBundleMessageSource featureMessageSource,
                                       Environment environment) {
        return new ResourceBundleFeatureSource(featureMessageSource, environment);
    }
}

