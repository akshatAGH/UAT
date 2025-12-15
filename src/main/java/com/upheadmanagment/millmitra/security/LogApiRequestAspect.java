/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.annotation.LogApiRequest;
import com.upheadmanagment.millmitra.entity.notification.WhatsAppApiLog;
import com.upheadmanagment.millmitra.repository.setting.WhatsAppApiLogRepo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * This class is an aspect that logs API requests and responses.
 * It captures the request and response data, including headers and body,
 * and saves it to the database.
 */
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class LogApiRequestAspect {

    private final HttpServletRequest request;
    private final HttpServletResponse response;
    private final WhatsAppApiLogRepo logRepository;
    private final ObjectMapper objectMapper;

    /**
     * Aspect to log API requests and responses.
     * This method captures the request and response data, including headers and body,
     * and saves it to the database.
     *
     * @param joinPoint     the join point
     * @param logApiRequest the annotation instance
     * @return the result of the method execution
     * @throws Throwable if any error occurs during method execution
     */
    @Around("@annotation(logApiRequest)")
    public Object logApiCall(ProceedingJoinPoint joinPoint, LogApiRequest logApiRequest) throws Throwable {
        WhatsAppApiLog logEntry = new WhatsAppApiLog();

        // Capture Request Data
        logEntry.setType(logApiRequest.type());
        logEntry.setRequestUrl(request.getRequestURI());
        logEntry.setRequestMethod(request.getMethod());
        logEntry.setRequestHeader(getHeaders(request));
        logEntry.setRequestBody(getRequestBody(joinPoint));

        // Proceed with actual method execution
        Object result;
        try {
            result = joinPoint.proceed();
            if (result instanceof ResponseEntity<?> responseEntity) {
                logEntry.setResponseCode(String.valueOf(responseEntity.getStatusCode().value()));
                logEntry.setResponseBody(objectMapper.writeValueAsString(responseEntity.getBody()));
            }
        } catch (Throwable throwable) {
            logEntry.setResponseCode("500");
            logEntry.setResponseBody(throwable.getMessage());
            throw throwable;
        }

        // Capture Response Headers
        logEntry.setResponseHeader(getHeaders(response));

        // Save Log Entry
        logRepository.save(logEntry);

        return result;
    }

    /**
     * Helper methods to extract headers and request body.
     */
    private String getHeaders(HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            headers.put(headerName, request.getHeader(headerName));
        }
        return headers.toString();
    }

    /**
     * Helper method to extract headers from HttpServletResponse.
     */
    private String getHeaders(HttpServletResponse response) {
        Map<String, String> headers = new HashMap<>();
        for (String headerName : response.getHeaderNames()) {
            headers.put(headerName, response.getHeader(headerName));
        }
        return headers.toString();
    }

    /**
     * Helper method to extract request body from the join point.
     */
    private String getRequestBody(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        try {
            return objectMapper.writeValueAsString(args);
        } catch (Exception e) {
            return "Unable to parse request body";
        }
    }
}