/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.enums.Language;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class MassagesUtil {

    @Autowired
    private MessageSource messageSource;
    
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
}
