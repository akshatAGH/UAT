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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Collections;

@Slf4j
@Configuration
@Lazy(value = false)
public class FirebaseConfig {

    @Autowired
    private Environment springEnv;

    /**
     * Creates a GoogleCredentials bean for Firebase authentication.
     * This bean is configured using the service account file specified in the GOOGLE_APPLICATION_CREDENTIALS environment variable.
     *
     * @return an instance of GoogleCredentials
     * @throws IOException if there is an error loading the credentials
     */
    @Bean
    @Lazy(value = false)
    public GoogleCredentials googleCredentials() throws IOException {
        String resource = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
        if (resource == null) {
            resource = springEnv.getProperty("google.application.credentials");
        }
        if (resource == null) {
            resource = System.getProperty("GOOGLE_APPLICATION_CREDENTIALS");
        }
        GoogleCredentials credentials;
        if (resource != null) {
            try (FileInputStream fis = new FileInputStream(resource)) {
                credentials = GoogleCredentials.fromStream(fis)
                        .createScoped(Collections.singletonList("https://www.googleapis.com/auth/firebase.messaging"));
            }
        } else {
            // Fallback: attempt to load default service account file from classpath
            ClassPathResource classPathResource = new ClassPathResource("service_account_key.json");
            if (!classPathResource.exists()) {
                throw new FileNotFoundException("Firebase service account file not found. Set GOOGLE_APPLICATION_CREDENTIALS or provide service_account_key.json on classpath.");
            }
            try (var is = classPathResource.getInputStream()) {
                credentials = GoogleCredentials.fromStream(is)
                        .createScoped(Collections.singletonList("https://www.googleapis.com/auth/firebase.messaging"));
            }
        }
        credentials.refreshIfExpired();
        log.info("Firebase credentials loaded. Access token {}", credentials.getAccessToken() != null ? credentials.getAccessToken() : "unknown");
        return credentials;
    }

    /**
     * Creates a FirebaseApp bean for Firebase messaging.
     * This bean is initialized only once and is not lazy-loaded.
     *
     * @param googleCredentials the GoogleCredentials bean
     * @return an instance of FirebaseApp
     */
    @Bean
    @Lazy(value = false)
    public FirebaseApp firebaseApp(GoogleCredentials googleCredentials) {
        synchronized (FirebaseConfig.class) {
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(googleCredentials)
                        .build();
                log.info("Initializing FirebaseApp...");
                return FirebaseApp.initializeApp(options);
            }
        }
        return FirebaseApp.getInstance();
    }

    /**
     * Creates a FirebaseMessaging bean for sending messages.
     * This bean is initialized only once and is not lazy-loaded.
     *
     * @param firebaseApp the FirebaseApp bean
     * @return an instance of FirebaseMessaging
     */
    @Bean
    @Lazy(value = false)
    FirebaseMessaging firebaseMessaging(FirebaseApp firebaseApp) {
        return FirebaseMessaging.getInstance(firebaseApp);
    }
}
