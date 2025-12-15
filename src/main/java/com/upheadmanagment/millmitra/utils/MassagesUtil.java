/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.enums.global.Language;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Utility class for handling language-specific messages.
 * This class provides methods to retrieve messages based on the request's language header.
 */
@Component
public class MassagesUtil {

    @Autowired
    private MessageSource messageSource;

    /**
     * Retrieves a message based on the provided key and parameters.
     * The message is selected based on the "Process_language" header in the request.
     *
     * @param key    The message key.
     * @param params The parameters for the message.
     * @return The localized message.
     */
    public String languageProcess(String key, Object[] params) {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            assert attributes != null;
            HttpServletRequest request = attributes.getRequest();
            String processLanguage = request.getHeader("Process_language");
            if (processLanguage.equalsIgnoreCase("en")) {
                return messageSource.getMessage(key, params, Language.ENGLISH.getLocale());
            } else if (processLanguage.equalsIgnoreCase("hi")) {
                return messageSource.getMessage(key, params, Language.HINDI.getLocale());
            } else {
                return messageSource.getMessage(key, params, Language.ENGLISH.getLocale());
            }
        } catch (Exception e) {
            return messageSource.getMessage(key, params, Language.ENGLISH.getLocale());
        }
    }

    /**
     * Retrieves a message based on the provided key.
     * The message is selected based on the "Process_language" header in the request.
     *
     * @param key The message key.
     * @return The localized message.
     */
    public String languageProcess(String key) {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            assert attributes != null;
            HttpServletRequest request = attributes.getRequest();
            String processLanguage = request.getHeader("Process_language");
            if (processLanguage.equalsIgnoreCase("en")) {
                return messageSource.getMessage(key, null, Language.ENGLISH.getLocale());
            } else if (processLanguage.equalsIgnoreCase("hi")) {
                return messageSource.getMessage(key, null, Language.HINDI.getLocale());
            } else {
                return messageSource.getMessage(key, null, Language.ENGLISH.getLocale());
            }
        } catch (Exception e) {
            return messageSource.getMessage(key, null, Language.ENGLISH.getLocale());
        }
    }

    /**
     * Retrieves a message based on the provided key.
     * The message is selected based on the "Process_language" header in the request.
     *
     * @param key   The message key.
     * @param model The language model containing the locale.
     * @return The localized message.
     */
    public String languageProcessByModel(String key, Language model) {
        try {
            return messageSource.getMessage(key, null, model.getLocale());
        } catch (Exception e) {
            return messageSource.getMessage(key, null, Language.ENGLISH.getLocale());
        }
    }
}
