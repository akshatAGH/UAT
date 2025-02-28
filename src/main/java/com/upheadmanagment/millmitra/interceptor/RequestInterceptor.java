/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.interceptor;

import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
public class RequestInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
//        log.info(request.getRequestURI());
        if (!request.getRequestURI().contains("/api/v1/mill-mitra/")) {
            return true;
        } else {
            if (StringUtils.hasLength(request.getHeader("Process_language")))
                return true;
            else {
                throw new MissingHeaderException("Required header Process_language is not present.");
            }
        }
    }
}