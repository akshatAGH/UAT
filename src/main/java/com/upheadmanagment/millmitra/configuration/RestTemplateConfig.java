/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.LoggingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestTemplate;

import java.io.FileInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Collections;

@Slf4j
@Configuration
public class RestTemplateConfig {

    @Autowired
    private LoggingService loggingService;

    /**
     * Load GoogleCredentials from the service account JSON located in the resources' folder.
     */
    @Bean
    @Lazy
    public GoogleCredentials googleCredentials() throws IOException, AppException {
        // Load the service account file using ClassPathResource
        ClassPathResource resource = new ClassPathResource("service_account_key.json");
        if (!resource.exists()) {
            throw new AppException("Service account key file not found");
        }
        GoogleCredentials credentials = GoogleCredentials.fromStream(new FileInputStream(resource.getFile()))
                .createScoped(Collections.singletonList("https://www.googleapis.com/auth/firebase.messaging"));
        log.info("Google Credential is {}", credentials.getAccessToken());
        credentials.refreshIfExpired();
        log.info("Firebase Access Token : {}", credentials.getAccessToken());
        return credentials;
    }


    /**
     * Initialize FirebaseApp with the provided GoogleCredentials.
     */
    @Bean
    public FirebaseApp firebaseApp(GoogleCredentials googleCredentials) {
        if (FirebaseApp.getApps().isEmpty()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(googleCredentials)
                    .build();
            return FirebaseApp.initializeApp(options);
        }
        return FirebaseApp.getInstance();
    }

    @Bean
    FirebaseMessaging firebaseMessaging(FirebaseApp firebaseApp) {
        return FirebaseMessaging.getInstance(firebaseApp);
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
            synchronized (googleCredentials) {
                googleCredentials.refreshIfExpired();
                String token = googleCredentials.getAccessToken().getTokenValue();
                request.getHeaders().add("Authorization", "Bearer " + token);
            }
            return execution.execute(request, body);
        };
    }

    /**
     * A simple logging interceptor.
     */
    private ClientHttpRequestInterceptor loggingInterceptor() {
        return (request, body, execution) -> {
            System.out.println("Request to: " + request.getURI());
//            loggingService.logRequest(request, body, execution); // TODO : GET error
            return execution.execute(request, body);
        };
    }
}
