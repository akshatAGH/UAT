/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.interceptor;

import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.exception.UserNotAllowException;
import com.upheadmanagment.millmitra.repository.UserRepo;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.UserInformationFromCache;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

@Slf4j
@Component
public class RequestInterceptor implements HandlerInterceptor {
    private final UserRepo userRepo;
    private final UserAuthProvider userAuthProvider;
    private final MassagesUtil massagesUtil;
    private final UserInformationFromCache userInformationFromCache;
    List<String> excludeUrl = List.of(
            "/api/v1/mill-mitra/auth",
            "/api/v1/mill-mitra/sauda/make-a-request",
            "/api/v1/mill-mitra/transport-request/sauda/network/callback",
            "/api/v1/mill-mitra/dispatch/process",
            "/api/v1/mill-mitra/dispatch/get-init/whatsapp",
            "/api/v1/mill-mitra/dispatch/get-product-info/whatsapp",
            "/api/v1/mill-mitra/tally/feedBack"
    );

    public RequestInterceptor(UserRepo userRepo, UserAuthProvider userAuthProvider, MassagesUtil massagesUtil, UserInformationFromCache userInformationFromCache) {
        this.userRepo = userRepo;
        this.userAuthProvider = userAuthProvider;
        this.massagesUtil = massagesUtil;
        this.userInformationFromCache = userInformationFromCache;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {


//        log.info(request.getRequestURI());
        if (!request.getRequestURI().contains("/api/v1/mill-mitra/")) {

            return true;
        } else {
            if (StringUtils.hasLength(request.getHeader("Process_language"))) {
                for (String url : excludeUrl) {
                    if (request.getRequestURI().contains(url)) {
                        return true;
                    }
                }
                if (userInformationFromCache.getUserFromCache(userAuthProvider.getUser().getUsername()).isUpdated()) {
                    throw new UserNotAllowException(massagesUtil.languageProcess("global.re-login.message"));
                }
                return true;
            } else {
                throw new MissingHeaderException("Required header Process_language is not present.");
            }
        }
    }
}