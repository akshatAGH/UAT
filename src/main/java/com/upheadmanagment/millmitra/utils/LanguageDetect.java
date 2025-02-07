/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Field;

@Slf4j
@Component
public class LanguageDetect {

    /**
     * This function retrieves the value of a primary field or, if null, tries an alternative field.
     *
     * @param obj          The object from which to retrieve the field values.
     * @param primaryField The primary field name.
     * @return The value of the primary field or alternative field.
     */
    public static String getFieldValue(Object obj, String primaryField) {
        String hindiField = primaryField + "Hindi";
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            String processLanguage = "en";
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                processLanguage = request.getHeader("Process_language");
            }
            Field primary = obj.getClass().getDeclaredField(primaryField);
            primary.setAccessible(true);
            String engValue = (String) primary.get(obj);
            String value;

            try {
                if (processLanguage.equalsIgnoreCase("hi")) {
                    Field alt = obj.getClass().getDeclaredField(hindiField);
                    alt.setAccessible(true);
                    value = (String) alt.get(obj);
                } else {
                    value = engValue;
                }
                if (StringUtils.hasLength(value)) {
                    return value;
                } else {
                    return engValue;
                }
            } catch (Exception e) {
                log.error("Alternative field '{}' not found in {}", hindiField, obj.getClass().getName());
                return engValue;
            }
        } catch (NoSuchFieldException e) {
            log.error("Primary field '{}' not found in {}", primaryField, obj.getClass().getName());
        } catch (IllegalAccessException e) {
            log.error("Unable to access field '{}' in {}", primaryField, obj.getClass().getName());
        }
        return "";
    }
}

