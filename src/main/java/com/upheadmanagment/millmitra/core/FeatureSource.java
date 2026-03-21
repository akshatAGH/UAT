/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.core;

import com.upheadmanagment.millmitra.exception.NoSuchFeatureException;
import org.springframework.lang.Nullable;

import java.util.Locale;

/**
 * Strategy interface for resolving core flags.
 *
 * <p>Mirrors Spring's {@link org.springframework.context.MessageSource} pattern exactly:
 * <ul>
 *   <li>{@code MessageSource}              ↔  {@code FeatureSource}</li>
 *   <li>{@code NoSuchMessageException}     ↔  {@link NoSuchFeatureException}</li>
 *   <li>{@code MessageSourceResolvable}    ↔  {@link FeatureSourceResolvable}</li>
 *   <li>{@code messages_{locale}.properties} ↔  {@code feature_{profile}.properties}</li>
 * </ul>
 *
 * <p>The primary implementation is
 * {@link com.upheadmanagment.millmitra.core.ResourceBundleFeatureSource}, registered
 * by {@link com.upheadmanagment.millmitra.configuration.FeatureSourceConfig}.
 *
 * <h3>Inject anywhere:</h3>
 * <pre>{@code
 * @Autowired
 * private FeatureSource featureSource;
 *
 * // safe read with fallback
 * boolean enabled = featureSource.isEnabled(FeatureKeys.OPEN_SAUDA_ACCESSIBILITY);
 *
 * // strict read – throws NoSuchFeatureException if key missing
 * boolean strict = featureSource.getFeature(FeatureKeys.DELIVERY_CHALLAN_ACCESSIBILITY);
 * }</pre>
 *
 * @see com.upheadmanagment.millmitra.configuration.FeatureSourceConfig
 * @see com.upheadmanagment.millmitra.configuration.MessageSourceConfig
 */
public interface FeatureSource {

    // ── With locale (full API) ────────────────────────────────────────────────

    /**
     * Resolve a core flag with a safe default fallback.
     *
     * @param featureKey   the core key (e.g. {@code "core.open_sauda.accessibility"})
     * @param defaultValue returned when the key is absent
     * @param locale       profile locale ({@code new Locale("shyam")}) or {@code null} to
     *                     auto-derive from the active Spring profile
     * @return resolved boolean, or {@code defaultValue} if not found
     */
    boolean getFeature(String featureKey, boolean defaultValue, @Nullable Locale locale);

    /**
     * Resolve a core flag without a default — throws if the key is absent.
     *
     * @param featureKey the core key
     * @param locale     profile locale or {@code null} to auto-derive from active profile
     * @return resolved boolean
     * @throws NoSuchFeatureException if the key is not configured in any property file
     */
    boolean getFeature(String featureKey, @Nullable Locale locale) throws NoSuchFeatureException;

    /**
     * Resolve a core using a {@link FeatureSourceResolvable} (multi-key fallback chain).
     *
     * @param resolvable encapsulates a priority-ordered list of keys and a default value
     * @param locale     profile locale or {@code null} to auto-derive
     * @return first resolved boolean from the key chain, or the resolvable's default
     */
    boolean getFeature(FeatureSourceResolvable resolvable, @Nullable Locale locale);

    // ── Convenience overloads (no locale — auto-derives from active profile) ─

    /**
     * Resolve with fallback — locale auto-derived from {@code spring.profiles.active}.
     */
    default boolean getFeature(String featureKey, boolean defaultValue) {
        return getFeature(featureKey, defaultValue, null);
    }

    /**
     * Resolve strictly — locale auto-derived from {@code spring.profiles.active}.
     *
     * @throws NoSuchFeatureException if key is absent
     */
    default boolean getFeature(String featureKey) throws NoSuchFeatureException {
        return getFeature(featureKey, null);
    }

    /**
     * Resolve via resolvable — locale auto-derived from {@code spring.profiles.active}.
     */
    default boolean getFeature(FeatureSourceResolvable resolvable) {
        return getFeature(resolvable, null);
    }

    // ── Shorthand helpers ─────────────────────────────────────────────────────

    /**
     * Returns {@code true} if the flag is enabled. Uses {@code false} as the safe default.
     * Locale auto-derived from active profile.
     */
    default boolean isEnabled(String featureKey) {
        return getFeature(featureKey, false);
    }

    /**
     * Returns {@code true} if the flag is enabled for the given locale.
     * Uses {@code false} as the safe default.
     */
    default boolean isEnabled(String featureKey, @Nullable Locale locale) {
        return getFeature(featureKey, false, locale);
    }
}

