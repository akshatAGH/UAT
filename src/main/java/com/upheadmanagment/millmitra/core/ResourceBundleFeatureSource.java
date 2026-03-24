/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.core;

import com.upheadmanagment.millmitra.exception.NoSuchFeatureException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.env.Environment;
import org.springframework.lang.Nullable;

import java.util.Locale;

/**
 * {@link FeatureSource} implementation backed by a {@link ResourceBundleMessageSource}.
 *
 * <p>Mirrors the exact strategy that {@link org.springframework.context.MessageSource}
 * uses for i18n: Java's {@code ResourceBundle} locale-resolution picks the right
 * properties file automatically.
 *
 * <h3>Profile → Locale → File resolution</h3>
 * <pre>
 *   spring.profiles.active  →  Locale          →  File loaded
 *   ──────────────────────────────────────────────────────────
 *   local                   →  Locale("local")  →  feature_local.properties
 *   dev                     →  Locale("dev")    →  feature_dev.properties
 *   prod                    →  Locale("prod")   →  feature_prod.properties
 *   shyam                   →  Locale("shyam")  →  feature_shyam.properties
 *   (none)                  →  Locale.ROOT      →  feature.properties
 * </pre>
 *
 * <p>Not annotated with {@code @Component} — registered explicitly as a {@code @Bean}
 * inside {@link com.upheadmanagment.millmitra.configuration.FeatureSourceConfig} so
 * the {@code featureMessageSource} dependency is injected unambiguously.
 *
 * @see FeatureSource
 * @see com.upheadmanagment.millmitra.configuration.FeatureSourceConfig
 */
@Slf4j
@RequiredArgsConstructor
public class ResourceBundleFeatureSource implements FeatureSource {

    /**
     * The {@code featureMessageSource} bean from {@code FeatureSourceConfig}.
     */
    private final ResourceBundleMessageSource featureMessageSource;

    /**
     * Used to derive the active-profile locale when no explicit locale is supplied.
     */
    private final Environment environment;

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>Uses {@code getMessage(code, args, locale)} (3-arg overload) internally.
     * Any exception (key not found, bundle missing) is swallowed and
     * {@code defaultValue} is returned instead.
     */
    @Override
    public boolean getFeature(String featureKey, boolean defaultValue, @Nullable Locale locale) {
        try {
            String value = featureMessageSource.getMessage(featureKey, null, resolveLocale(locale));
            return Boolean.parseBoolean(value.trim());
        } catch (Exception e) {
            log.debug("Feature flag '{}' not found — using default: {}", featureKey, defaultValue);
            return defaultValue;
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Calls the 3-arg {@code getMessage} overload which throws
     * {@link org.springframework.context.NoSuchMessageException} when the key is absent;
     * that exception is wrapped into {@link NoSuchFeatureException}.
     */
    @Override
    public boolean getFeature(String featureKey, @Nullable Locale locale) throws NoSuchFeatureException {
        try {
            String value = featureMessageSource.getMessage(featureKey, null, resolveLocale(locale));
            return Boolean.parseBoolean(value.trim());
        } catch (Exception e) {
            throw new NoSuchFeatureException(featureKey, e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Iterates {@link FeatureSourceResolvable#getFeatureKeys()} in priority order.
     * The resolvable's own {@link FeatureSourceResolvable#getLocale()} takes precedence
     * over the {@code locale} argument; both fall back to the active-profile locale.
     */
    @Override
    public boolean getFeature(FeatureSourceResolvable resolvable, @Nullable Locale locale) {
        // Resolvable locale > call-site locale > active-profile locale
        Locale resolved = resolveLocale(
                resolvable.getLocale() != null ? resolvable.getLocale() : locale
        );

        for (String key : resolvable.getFeatureKeys()) {
            try {
                String value = featureMessageSource.getMessage(key, null, resolved);
                return Boolean.parseBoolean(value.trim()); // found — stop iterating
            } catch (Exception ignored) {
                // Key not found in this bundle — try next key in the chain
            }
        }

        log.debug("No key resolved from resolvable {} — using default: {}",
                java.util.Arrays.toString(resolvable.getFeatureKeys()), resolvable.getDefaultValue());
        return resolvable.getDefaultValue();
    }

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Maps an explicit {@link Locale} or (when {@code null}) the first active Spring profile
     * to a {@link Locale} so that {@code ResourceBundle} picks the right file.
     *
     * <p>Falls back to {@link Locale#ROOT} when neither a locale nor an active profile
     * is present — which resolves to the base {@code feature.properties} file.
     *
     * @param locale explicit locale passed by the caller, may be {@code null}
     * @return resolved {@link Locale}, never {@code null}
     */
    private Locale resolveLocale(@Nullable Locale locale) {
        if (locale != null) {
            return locale;
        }
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length > 0) {
            return new Locale(profiles[0]);   // "local" → Locale("local") → feature_local.properties
        }
        return Locale.ROOT;                   // → feature.properties (base fallback)
    }
}


