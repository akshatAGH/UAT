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
