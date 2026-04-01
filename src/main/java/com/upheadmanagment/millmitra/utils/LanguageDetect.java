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
import java.util.Collections;
import java.util.List;

/**
 * Utility class for language detection and field value retrieval.
 * This class provides methods to retrieve field values based on the request language (English or Hindi).
 */
@Slf4j
@Component
public class LanguageDetect {

    /**
     * Retrieves the value of a primary field or, if null, tries an alternative field based on the request language.
     *
     * @param obj          The object from which to retrieve the field values.
     * @param primaryField The primary field name.
     * @return The value of the primary field or alternative field.
     */
    public static String getFieldValue(Object obj, String primaryField) {
        String hindiField = primaryField + "Hindi";
        try {
            String processLanguage = getRequestLanguage();

            Field primary = obj.getClass().getDeclaredField(primaryField);
            primary.setAccessible(true);
            String engValue = (String) primary.get(obj);
            String value;

            try {
                if ("hi".equalsIgnoreCase(processLanguage)) {
                    Field alt = obj.getClass().getDeclaredField(hindiField);
                    alt.setAccessible(true);
                    value = (String) alt.get(obj);
                } else {
                    value = engValue;
                }

                return StringUtils.hasLength(value) ? value : engValue;
            } catch (Exception e) {
                log.warn("Alternative field '{}' not found in {}, for getFieldValue()", hindiField, obj.getClass().getName());
                return engValue;
            }
        } catch (NoSuchFieldException e) {
            log.error("Primary field '{}' not found in {}, for getFieldValue()", primaryField, obj.getClass().getName());
        } catch (IllegalAccessException e) {
            log.error("Unable to access field '{}' in {}, for getFieldValue()", primaryField, obj.getClass().getName());
        }
        return "";
    }

    /**
     * Retrieves the value of a List field in either English or Hindi based on request language.
     *
     * @param obj          The object from which to retrieve the field values.
     * @param primaryField The primary field name for the List.
     * @return The List value in preferred language, or an empty list if not found.
     */
    @SuppressWarnings("unchecked")
    public static List<String> getListFieldValue(Object obj, String primaryField) {
        String hindiField = primaryField + "Hindi";
        try {
            String processLanguage = getRequestLanguage();

            Field primary = obj.getClass().getDeclaredField(primaryField);
            primary.setAccessible(true);
            List<String> engValue = (List<String>) primary.get(obj);
            List<String> value;

            try {
                if ("hi".equalsIgnoreCase(processLanguage)) {
                    Field alt = obj.getClass().getDeclaredField(hindiField);
                    alt.setAccessible(true);
                    value = (List<String>) alt.get(obj);
                } else {
                    value = engValue;
                }

                return (value != null && !value.isEmpty()) ? value : engValue;
            } catch (Exception e) {
                log.warn("Alternative field '{}' not found in {}, for getListFieldValue()", hindiField, obj.getClass().getName());
                return engValue;
            }
        } catch (NoSuchFieldException e) {
            log.error("Primary field '{}' not found in {}, for getListFieldValue()", primaryField, obj.getClass().getName());
        } catch (IllegalAccessException e) {
            log.error("Unable to access field '{}' in {}, for getListFieldValue()", primaryField, obj.getClass().getName());
        }
        return Collections.emptyList();
    }

    /**
     * Retrieves the request language from the HTTP header.
     *
     * @return The preferred language ("hi" for Hindi, default "en" for English).
     */
    public static String getRequestLanguage() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String language = request.getHeader("Process_language");
            return StringUtils.hasLength(language) ? language : "en";
        }
        return "en"; // Default to English if no language is specified
    }
}
