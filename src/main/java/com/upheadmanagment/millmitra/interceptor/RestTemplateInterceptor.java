/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.interceptor;

import com.upheadmanagment.millmitra.entity.WhatsAppApiLog;
import com.upheadmanagment.millmitra.repository.WhatsAppApiLogRepo;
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

@Component
@Slf4j
public class RestTemplateInterceptor implements ClientHttpRequestInterceptor {

    @Autowired
    private WhatsAppApiLogRepo whatsAppApiLogRepo;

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

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        Long id = logRequestDetails(request, body);
        ClientHttpResponse response = execution.execute(request, body);
        return logAndCacheResponse(response, id);
    }

    private Long logRequestDetails(HttpRequest request, byte[] body) {
        String requestUrl = request.getURI().toString();

        return whatsAppApiLogRepo.save(
                WhatsAppApiLog.builder()
                        .requestUrl(requestUrl)
                        .requestMethod(String.valueOf(request.getMethod()))
                        .responseHeader(String.valueOf(request.getHeaders()))
                        .responseBody(new String(body, StandardCharsets.UTF_8))
                        .build()
        ).getId();
    }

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
