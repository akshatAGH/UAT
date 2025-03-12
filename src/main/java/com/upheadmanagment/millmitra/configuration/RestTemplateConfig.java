/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.upheadmanagment.millmitra.service.LoggingService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Collections;

@Configuration
public class RestTemplateConfig {

    private final LoggingService loggingService;

    public RestTemplateConfig(LoggingService loggingService) {
        this.loggingService = loggingService;
    }

    /**
     * Load GoogleCredentials from the service account JSON located in the resources' folder.
     */
    @Bean
    public GoogleCredentials googleCredentials() throws IOException {
        InputStream serviceAccount = getClass().getClassLoader().getResourceAsStream("service_account_key.json");
        if (serviceAccount == null) {
            throw new IOException("Firebase service account file not found in resources.");
        }
        GoogleCredentials credentials = GoogleCredentials.fromStream(serviceAccount);
        // Set the required scope for Firebase Cloud Messaging
        if (credentials.createScopedRequired()) {
            credentials = credentials.createScoped(
                    Collections.singletonList("https://www.googleapis.com/auth/firebase.messaging"));
        }
        return credentials;
    }

    /**
     * Initialize FirebaseApp with the provided GoogleCredentials.
     */
    @Bean
    public FirebaseApp firebaseApp(GoogleCredentials googleCredentials) {
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setCredentials(googleCredentials)
                .build();
        return FirebaseApp.initializeApp(options);
    }

    /**
     * Configure a RestTemplate bean named 'fireBaseAuth' with authentication interceptor.
     */
    @Bean
    @Qualifier("fireBaseAuth")
    public RestTemplate fireBaseAuthRestTemplate(RestTemplateBuilder builder, GoogleCredentials googleCredentials) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))   // Connection timeout
                .setReadTimeout(Duration.ofSeconds(10))       // Read timeout
                .additionalInterceptors(authInterceptor(googleCredentials), loggingInterceptor())
                .build();
    }

    /**
     * Interceptor to add Authorization header using the GoogleCredentials.
     */
    private ClientHttpRequestInterceptor authInterceptor(GoogleCredentials googleCredentials) {
        return (request, body, execution) -> {
            googleCredentials.refreshIfExpired();
            String token = googleCredentials.getAccessToken().getTokenValue();
            request.getHeaders().add("Authorization", "Bearer " + token);
            return execution.execute(request, body);
        };
    }

    /**
     * A simple logging interceptor.
     */
    private ClientHttpRequestInterceptor loggingInterceptor() {
        return (request, body, execution) -> {
            System.out.println("Request to: " + request.getURI());
            loggingService.logRequest(request,body,execution);
            return execution.execute(request, body);
        };
    }
}
