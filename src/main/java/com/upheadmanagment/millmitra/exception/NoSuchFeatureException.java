/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.exception;

import org.springframework.core.NestedRuntimeException;
import org.springframework.lang.Nullable;

/**
 * Exception thrown when a required core flag key is not configured
 * in any of the {@code core*.properties} files.
 *
 * <p>Mirrors Spring's {@link org.springframework.context.NoSuchMessageException}:
 * it is an <em>unchecked</em> runtime exception (extends {@link NestedRuntimeException})
 * so it can be declared in a {@code throws} clause for documentation purposes without
 * forcing callers to catch it.
 *
 * <p>Thrown by {@link com.upheadmanagment.millmitra.core.FeatureSource#getFeature(String)}
 * and its locale-aware overload when the key is absent and no default was supplied.
 *
 * @see com.upheadmanagment.millmitra.core.FeatureSource
 */
public class NoSuchFeatureException extends NestedRuntimeException {

    /**
     * Constructs an exception for a missing core key.
     *
     * @param featureKey the key that could not be resolved
     */
    public NoSuchFeatureException(String featureKey) {
        super("No core flag found for key: '" + featureKey + "'");
    }

    /**
     * Constructs an exception for a missing core key with a root cause.
     *
     * @param featureKey the key that could not be resolved
     * @param cause      the underlying cause (e.g. {@link java.util.MissingResourceException})
     */
    public NoSuchFeatureException(String featureKey, @Nullable Throwable cause) {
        super("No core flag found for key: '" + featureKey + "'", cause);
    }
}

