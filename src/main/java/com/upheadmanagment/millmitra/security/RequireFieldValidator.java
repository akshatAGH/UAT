/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.security;

import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.exception.RequireFieldValidationException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
public class RequireFieldValidator implements ConstraintValidator<RequireField, Object> {
    private String message;

    @Override
    public void initialize(RequireField constraintAnnotation) {
        this.message = constraintAnnotation.message();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
//        log.info("Validating required field : {}", value);
        if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
            throw new RequireFieldValidationException(message);
        }
        return true;
    }
}


