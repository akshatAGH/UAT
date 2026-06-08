/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.core;

import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.env.Environment;
import java.util.Locale;

/**
 * Resolves feature flags from {@code feature*.properties} for use outside of
 * {@link FeatureSource} (e.g. Spring {@code @Conditional} evaluation at startup).
 */
public final class FeatureFlagResolver {

    private static final ResourceBundleMessageSource FEATURE_MESSAGE_SOURCE = createMessageSource();

    private FeatureFlagResolver() {
    }

    public static boolean isEnabled(Environment environment, String featureKey, boolean defaultValue) {
        try {
            String value = FEATURE_MESSAGE_SOURCE.getMessage(featureKey, null, resolveLocale(environment));
            return Boolean.parseBoolean(value.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private static ResourceBundleMessageSource createMessageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasenames("feature");
        source.setDefaultEncoding("UTF-8");
        source.setUseCodeAsDefaultMessage(false);
        return source;
    }

    private static Locale resolveLocale(Environment environment) {
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length > 0) {
            return new Locale(profiles[0]);
        }
        return Locale.ROOT;
    }
}
