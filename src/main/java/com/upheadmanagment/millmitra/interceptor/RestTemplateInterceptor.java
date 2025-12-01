/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.interceptor;

import com.upheadmanagment.millmitra.entity.notification.WhatsAppApiLog;
import com.upheadmanagment.millmitra.repository.setting.WhatsAppApiLogRepo;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Interceptor for logging and caching HTTP requests and responses.
 * This interceptor is used to log the details of the request and response
 * for WhatsApp API calls.
 */
@Component
@Slf4j
public class RestTemplateInterceptor implements ClientHttpRequestInterceptor {

    @Autowired
    private WhatsAppApiLogRepo whatsAppApiLogRepo;

    /**
     * Retrieves the current request URL from the servlet context.
     *
     * @return The request URL as a string, or an empty string if an error occurs.
     */
    public static String getRequestUrl() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            assert attributes != null;
            HttpServletRequest request = attributes.getRequest();
            return request.getRequestURL().toString();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Intercepts the HTTP request and logs the details.
     *
     * @param request   The HTTP request to intercept.
     * @param body      The request body as a byte array.
     * @param execution The execution context for the request.
     * @return The HTTP response after logging the details.
     * @throws IOException If an I/O error occurs during the interception.
     */
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        Long id = logRequestDetails(request, body);
        ClientHttpResponse response = execution.execute(request, body);
        return logAndCacheResponse(response, id);
    }

    /**
     * Logs the request details and saves them to the database.
     *
     * @param request The HTTP request to log.
     * @param body    The request body as a byte array.
     * @return The ID of the logged request entry.
     */
    private Long logRequestDetails(HttpRequest request, byte[] body) {
//        String requestUrl = request.getURI().toString();

        return whatsAppApiLogRepo.save(
                WhatsAppApiLog.builder()
                        .requestUrl("--")
                        .requestMethod(String.valueOf(request.getMethod()))
                        .responseHeader(String.valueOf(request.getHeaders()))
                        .responseBody(new String(body, StandardCharsets.UTF_8))
                        .build()
        ).getId();
    }

    /**
     * Logs and caches the response details.
     *
     * @param response The HTTP response to log.
     * @param id       The ID of the request log entry.
     * @return The HTTP response after logging the details.
     * @throws IOException If an I/O error occurs during logging.
     */
    private ClientHttpResponse logAndCacheResponse(ClientHttpResponse response, Long id) throws IOException {
        String status = response.getStatusCode().toString();
        byte[] body = response.getBody().readAllBytes();

        // Log response details
        WhatsAppApiLog externalAPILog = whatsAppApiLogRepo.findById(id).orElse(new WhatsAppApiLog());
        externalAPILog.setResponseHeader(String.valueOf(response.getHeaders()));
        externalAPILog.setResponseBody(new String(body, StandardCharsets.UTF_8));
        externalAPILog.setResponseCode(status);
        whatsAppApiLogRepo.save(externalAPILog);

        // Forward the response
        return new ClientHttpResponse() {
            @Override
            public InputStream getBody() {
                return new ByteArrayInputStream(body);
            }

            @Override
            public HttpStatusCode getStatusCode() throws IOException {
                return response.getStatusCode();
            }

            @Override
            public String getStatusText() throws IOException {
                return response.getStatusText();
            }

            @Override
            public void close() {
                response.close();
            }

            @Override
            public HttpHeaders getHeaders() {
                return response.getHeaders();
            }
        };
    }

}
