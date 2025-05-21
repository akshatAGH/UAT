/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.annotation;

import com.upheadmanagment.millmitra.security.RequireFieldValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom annotation to enforce that a field is required.
 *
 * <p>This annotation can be applied to fields to ensure that they are not null or empty
 * during validation. It is processed by the {@link RequireFieldValidator} class, which
 * implements the validation logic for various data types.</p>
 *
 * <p>Usage example:</p>
 * <pre>
 * {@code
 * @RequireField(message = "Name is required")
 * private String name;
 * }
 * </pre>
 *
 * <p>Attributes:</p>
 * <ul>
 *   <li><b>message</b>: Custom error message to be displayed when validation fails. Default is "This field is required".</li>
 *   <li><b>groups</b>: Allows grouping of constraints. Default is an empty array.</li>
 *   <li><b>payload</b>: Can be used by clients to assign custom payload objects to a constraint. Default is an empty array.</li>
 * </ul>
 *
 * <p>Retention policy is set to RUNTIME, so the annotation is available at runtime
 * for reflection. It can only be applied to fields.</p>
 */
@Target({ElementType.FIELD}) // Annotation can only be applied to fields.
@Retention(RetentionPolicy.RUNTIME) // Annotation is retained at runtime.
@Constraint(validatedBy = RequireFieldValidator.class)
public @interface RequireField {
    /**
     * Specifies the custom error message to be used when validation fails.
     *
     * @return the error message, default is "This field is required".
     */
    String message() default "This field is required";

    /**
     * Specifies the groups the constraint belongs to.
     *
     * @return an array of groups, default is an empty array.
     */
    Class<?>[] groups() default {};

    /**
     * Specifies custom payload objects for the constraint.
     *
     * @return an array of payload classes, default is an empty array.
     */
    Class<? extends Payload>[] payload() default {};
}