/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security;

import com.upheadmanagment.millmitra.annotation.RequireField;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

/**
 * Validator for the {@link RequireField} annotation.
 * This class implements the {@link ConstraintValidator} interface to provide custom validation logic.
 * It checks if the annotated field is not null and meets specific criteria based on its type.
 */
@Slf4j
public class RequireFieldValidator implements ConstraintValidator<RequireField, Object> {
    private String message;

    /**
     * Initializes the validator with the specified annotation.
     *
     * @param constraintAnnotation the annotation instance for the constraint
     */
    @Override
    public void initialize(RequireField constraintAnnotation) {
        this.message = constraintAnnotation.message();
    }

    /**
     * Validates the given value based on its type.
     *
     * @param value   the value to validate
     * @param context the validation context
     * @return true if the value is valid, false otherwise
     */
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            setValidationError(context);
            return false;
        }
        if (value instanceof String) {
            if (!StringUtils.hasLength(((String) value).trim())) {
                setValidationError(context);
                return false;
            }
        } else if (value instanceof Long || value instanceof Integer) {
            return true;
        } else if (value instanceof BigDecimal) {
            return true;
        } else if (value instanceof List) {
            return true;
        } else if (value instanceof Boolean) {
            return true;
        } else {
            log.warn("Unsupported type for validation: {}", value.getClass().getName());
        }
        return true;
    }

    /**
     * Sets the validation error message in the context.
     *
     * @param context the validation context
     */
    private void setValidationError(ConstraintValidatorContext context) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
    }
}
