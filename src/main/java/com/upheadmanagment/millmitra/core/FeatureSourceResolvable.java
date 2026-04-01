/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.core;

import org.springframework.lang.Nullable;

import java.util.Locale;

/**
 * Strategy interface for objects that can be resolved to a core flag value.
 *
 * <p>Mirrors Spring's {@link org.springframework.context.MessageSourceResolvable}.
 * Useful when a single core may have multiple fallback keys, or when the
 * locale / default must travel with the request rather than be looked up globally.
 *
 * <h3>Inline usage example:</h3>
 * <pre>{@code
 * boolean enabled = featureSource.getFeature(() -> new String[]{
 *     "core.open_sauda.v2.accessibility",   // check new key first
 *     "core.open_sauda.accessibility"        // fall back to legacy key
 * }, false);
 * }</pre>
 *
 * <h3>Named constant usage:</h3>
 * <pre>{@code
 * FeatureSourceResolvable resolvable = FeatureSourceResolvable.of(
 *     new String[]{ FeatureKeys.OPEN_SAUDA_ACCESSIBILITY }, false
 * );
 * boolean enabled = featureSource.getFeature(resolvable);
 * }</pre>
 *
 * @see FeatureSource
 */
public interface FeatureSourceResolvable {

    /**
     * Create a simple resolvable from a key array and default value.
     *
     * @param keys         core keys in priority order
     * @param defaultValue fallback value
     * @return a {@link FeatureSourceResolvable} instance
     */
    static FeatureSourceResolvable of(String[] keys, boolean defaultValue) {
        return new FeatureSourceResolvable() {
            @Override
            public String[] getFeatureKeys() {
                return keys;
            }

            @Override
            public boolean getDefaultValue() {
                return defaultValue;
            }
        };
    }

    /**
     * Create a simple resolvable from a single key and default value.
     *
     * @param key          the core key
     * @param defaultValue fallback value
     * @return a {@link FeatureSourceResolvable} instance
     */
    static FeatureSourceResolvable of(String key, boolean defaultValue) {
        return of(new String[]{key}, defaultValue);
    }

    /**
     * Return the core keys to try, in priority order.
     * The first key that resolves to a value wins.
     *
     * @return non-null array of core keys
     */
    String[] getFeatureKeys();

    /**
     * Return the default value used when none of the keys resolve.
     *
     * @return fallback boolean value
     */
    boolean getDefaultValue();

    // ── Factory helpers ───────────────────────────────────────────────────────

    /**
     * Optional locale to use during resolution.
     * When {@code null}, the {@link FeatureSource} implementation derives the locale
     * from the active Spring profile (e.g. {@code "shyam"} → {@code feature_shyam.properties}).
     *
     * @return {@link Locale} or {@code null}
     */
    @Nullable
    default Locale getLocale() {
        return null;
    }

    /**
     * Optional arguments reserved for future extensibility (interpolation, etc.).
     *
     * @return argument array or {@code null}
     */
    @Nullable
    default Object[] getArguments() {
        return null;
    }
}

