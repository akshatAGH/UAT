/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.enums.global.Language;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedCredentialsNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.Map;

/**
 * Custom AuthenticationEntryPoint to handle unauthorized access.
 * This class implements the AuthenticationEntryPoint interface to provide custom error responses
 * when authentication fails or is not provided.
 */
@Slf4j
@Component
public class UserAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    @Autowired
    private MessageSource messageSource;

    /**
     * Handles unauthorized access by sending a custom error response.
     * This method is called when an AuthenticationException occurs.
     * It sets the response status to 401 (Unauthorized) and sends a JSON response
     *
     * @param request       the HttpServletRequest
     * @param response      the HttpServletResponse
     * @param authException the AuthenticationException
     * @throws IOException if an I/O error occurs
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException {
        if (authException instanceof BadCredentialsException || authException instanceof PreAuthenticatedCredentialsNotFoundException
                || authException instanceof InsufficientAuthenticationException) {
            GlobalResponse<Object> globalResponse = new GlobalResponse<>();
            globalResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            if (StringUtils.hasLength(request.getHeader("Process_language")) && request.getHeader("Process_language").equalsIgnoreCase("hi")) {
                globalResponse.setMessage(messageSource.getMessage("global.unAuthorize.message", null, Language.HINDI.getLocale()));
            } else {
                globalResponse.setMessage(messageSource.getMessage("global.unAuthorize.message", null, Language.ENGLISH.getLocale()));
            }
            globalResponse.setData(Map.of());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            OBJECT_MAPPER.writeValue(response.getOutputStream(), globalResponse);
        } else {
            GlobalResponse<Object> globalResponse = new GlobalResponse<>();
            globalResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            globalResponse.setMessage(authException.getMessage());
            globalResponse.setData(Map.of());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            OBJECT_MAPPER.writeValue(response.getOutputStream(), globalResponse);
        }
    }

}
