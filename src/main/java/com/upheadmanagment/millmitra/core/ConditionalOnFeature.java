/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.core;

import org.springframework.context.annotation.Conditional;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Registers the annotated type only when the given key is {@code true} in
 * {@code feature.properties} / {@code feature_{profile}.properties}.
 *
 * @see FeatureSource#isEnabled(String)
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(OnFeatureCondition.class)
public @interface ConditionalOnFeature {

    /** Feature key (e.g. {@code feature.ai.chat.enabled}). */
    String value();

    /** When the key is absent, treat as this value (default {@code false}). */
    boolean matchIfMissing() default false;
}
