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
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Collections;

@Slf4j
@Configuration
@Lazy(value = false)
public class FirebaseConfig {

    @Bean
    @Lazy(value = true)
    public GoogleCredentials googleCredentials() throws IOException, AppException {
        // Load the service account file using ClassPathResource
        String resource = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
        if (resource == null) {
            throw new FileNotFoundException("GOOGLE_APPLICATION_CREDENTIALS environment variable not set");
        }
        GoogleCredentials credentials = GoogleCredentials.fromStream(new FileInputStream(resource))
                .createScoped(Collections.singletonList("https://www.googleapis.com/auth/firebase.messaging"));
        log.info("Google Credential is {}", credentials.getAccessToken());
        credentials.refreshIfExpired();
        log.info("Firebase Access Token : {}", credentials.getAccessToken());
        return credentials;
    }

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

    @Bean
    @Lazy(value = false)
    FirebaseMessaging firebaseMessaging(FirebaseApp firebaseApp) {
        return FirebaseMessaging.getInstance(firebaseApp);
    }
}
