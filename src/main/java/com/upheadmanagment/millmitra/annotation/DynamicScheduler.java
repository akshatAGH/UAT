/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.annotation;

import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark methods for dynamic scheduling based on specific properties.
 * The properties are defined in the {@link SchedulerPropertyEnum} enum.
 * <p>
 * This annotation can be used to dynamically control the scheduling of methods
 * based on the specified properties.
 * </p>
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface DynamicScheduler {
    SchedulerPropertyEnum[] value() default {SchedulerPropertyEnum.NONE};
}
