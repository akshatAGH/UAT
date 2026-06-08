/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.interceptor;

import com.upheadmanagment.millmitra.exception.UserNotAllowException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.UserInformationFromCache;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * Interceptor to handle requests and check for required headers and user information.
 * This interceptor is applied to specific URL patterns and ensures that the request contains
 * the necessary headers and that the user is allowed to proceed.
 */
@Slf4j
@Component
public class RequestInterceptor implements HandlerInterceptor {
    private final UserRepo userRepo;
    private final UserAuthProvider userAuthProvider;
    private final MassagesUtil massagesUtil;
    private final UserInformationFromCache userInformationFromCache;

    /**
     * List of URL patterns to exclude from the interceptor's checks.
     * These URLs will be allowed to pass through without any checks.
     */
    List<String> excludeUrl = List.of(
            "/api/v1/mill-mitra/auth",
            "/api/v1/mill-mitra/sauda/make-a-request",
            "/api/v1/mill-mitra/transport-request/sauda/network/callback",
            "/api/v1/mill-mitra/dispatch/process",
            "/api/v1/mill-mitra/dispatch/get-init/whatsapp",
            "/api/v1/mill-mitra/dispatch/get-product-info/whatsapp",
            "/api/v1/mill-mitra/tally/feedBack",
            "/api/v1/mill-mitra/inbounding/voucher-up/preview",
            "/api/v1/mill-mitra/temporary-leader/create-or-update",
            "/api/v1/mill-mitra/stock-item/create-or-update",
            "/api/v1/mill-mitra/collection/create",
            "/api/v1/mill-mitra/tally/sales/voucher-up/preview",
            "/api/v1/mill-mitra/inventory/purchase-orders/report/preview",
            "/api/v1/mill-mitra/region/whatsapp/getAll"
    );

    /**
     * Constructor to initialize the RequestInterceptor with required dependencies.
     *
     * @param userRepo                 The User repository for user-related operations.
     * @param userAuthProvider         The User authentication provider for user authentication.
     * @param massagesUtil             Utility class for handling messages.
     * @param userInformationFromCache Cache for storing user information.
     */
    public RequestInterceptor(UserRepo userRepo, UserAuthProvider userAuthProvider, MassagesUtil massagesUtil, UserInformationFromCache userInformationFromCache) {
        this.userRepo = userRepo;
        this.userAuthProvider = userAuthProvider;
        this.massagesUtil = massagesUtil;
        this.userInformationFromCache = userInformationFromCache;
    }

    /**
     * Pre-handle method to check for required headers and user information before processing the request.
     * <p>
     * Conditions :
     * <ol>
     *     <li> Request URI contains "/api/v1/mill-mitra/"</li>
     *     <li> Request header "Process_language" is present</li>
     *     <li> User information is updated or not</li>
     * </ol>
     * Exceptions :
     * <ol>
     *     <li> If user information is not updated, {@code throw UserNotAllowException}</li>
     *     <li> If request URI contains any of the excluded URLs, allow the request to proceed</li>
     *     <li> If the request does not contain the required header, {@code throw MissingHeaderException}</li>
     *     <li> If the request does not match any of the above conditions, allow the request to proceed</li>
     * </ol>
     *
     * @param request  The HTTP request.
     * @param response The HTTP response.
     * @param handler  The handler for the request.
     * @return true if the request can proceed, false otherwise.
     * @throws Exception if an error occurs during processing.
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
//        log.info(request.getRequestURI());
        if (!request.getRequestURI().contains("/api/v1/mill-mitra/")) {

            return true;
        } else {
            // Default to "en" if Process_language header is not present
            for (String url : excludeUrl) {
                if (request.getRequestURI().contains(url)) {
                    return true;
                }
            }
            if (StringUtils.hasLength(request.getHeader("Process_language"))) {
                if (userInformationFromCache.getUserFromCache(userAuthProvider.getUser().getUsername()).isUpdated()) {
                    throw new UserNotAllowException(massagesUtil.languageProcess("global.re-login.message"));
                }
            }
            return true;
        }
    }
}