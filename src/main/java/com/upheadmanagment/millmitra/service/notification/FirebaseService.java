/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.notification;

import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Notification;
import com.upheadmanagment.millmitra.dto.helper.firebase.GenericMessage;
import com.upheadmanagment.millmitra.dto.helper.firebase.GenericMulticastMessage;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.repository.auth.RoleRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRolesRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class FirebaseService {
    @Autowired
    private UserRepo userRepo;
    @Autowired
    private UserRolesRepo userRolesRepo;
    @Autowired
    private RoleRepo roleRepo;

    /**
     * Method Name: sendIndividualNotification
     * <p>
     * Sends a notification to an individual user based on their FCM token.
     * <p>
     * Logic:
     * - Initializes the request body with additional details like root name and role.
     * - Creates a `GenericMessage` object using the provided title, description, and FCM token.
     * - Sends the notification using Firebase Messaging.
     * - Handles and logs any exceptions that occur during the process.
     *
     * @param title       the title of the notification
     * @param description the description of the notification
     * @param role        the role of the user
     * @param rootName    the root name associated with the notification
     * @param fcmToken    the FCM token of the user
     * @param requestBody additional details to include in the notification
     * @return an object representing the result of the notification sending process
     */
    public Object sendIndividualNotification(String title, String description, Roles role, String rootName, String fcmToken, Map<String, String> requestBody) {
        try {
            requestBody = new HashMap<>(requestBody);

            requestBody.put("rootName", rootName);
            requestBody.put("role", role.name());
            GenericMessage message = GenericMessage.of(
                    fcmToken,
                    Notification.builder()
                            .setTitle(title)
                            .setBody(description)
                            .build(),
                    requestBody
            );
            return FirebaseMessaging.getInstance().send(message.toFirebaseMessage());
        } catch (Exception e) {
            log.error("Error while sending notification", e);
            return null;
        }
    }

    /**
     * sendNotification
     * <p>
     * Sends a notification to all users with the specified role.
     * <p>
     * Logic:
     * - Collects FCM tokens for users with the given role.
     * - Constructs a multicast message with the provided title, description, and additional request body details.
     * - Sends the notification using Firebase Messaging.
     * - Logs the success and failure counts of the batch response.
     *
     * @param title       the title of the notification
     * @param description the description of the notification
     * @param rootName    the root name associated with the notification
     * @param role        the role of the users to send the notification to
     * @param requestBody additional details to include in the notification
     * @throws Exception if an error occurs while sending the notification
     */
    @Async
    public void sendNotification(String title, String description, String rootName, Roles role, Map<String, String> requestBody) {
        try {
            log.info("Sending notification to role: {}", role);
            List<String> fcmToken = collectFcmTokens(role);
            if (fcmToken.isEmpty())
                return;
            requestBody = Objects.nonNull(requestBody) ? new HashMap<>(requestBody) : new HashMap<>();

            requestBody.put("rootName", rootName);
            requestBody.put("role", role.name());
            GenericMulticastMessage message = GenericMulticastMessage.of(
//                    List.of("ffusgEAMQTueDwNWACdbVk:APA91bHF_JEW0b0FXZcXDvjYx2KpS8GPw9eXXjB8WG4obNdZ-ot9avwa6SBLR4J3aqSf3oqZZee4JkSV3tI3lCCTOpH-LJh9a6Z7AvmLKfizmwyxBJaMLuQ"),
                    fcmToken,
                    Notification.builder()
                            .setTitle(title)
                            .setBody(description)
                            .build(),
                    requestBody
            );
            BatchResponse response = FirebaseMessaging.getInstance().sendEachForMulticast(message.toFirebaseMessage());
            log.info("FCM Tokens: {}", fcmToken);
            log.info("Batch response: Success : {}, Failure : {}", response.getSuccessCount(), response.getFailureCount());
        } catch (Exception e) {
            log.error("Error while sending notification", e);
        }
    }

    /**
     * collectFcmTokens
     * <p>
     * Collects FCM tokens for all users with the specified role.
     * <p>
     * Logic:
     * - Fetches all users with the given role who are not marked as deleted.
     * - Extracts and filters non-null FCM tokens from the user list.
     * - Returns an empty list if no tokens are found.
     *
     * @param role the role of the users whose FCM tokens are to be collected
     * @return a list of FCM tokens for the specified role
     */
    public List<String> collectFcmTokens(Roles role) {
        List<String> tokens = userRepo.findAllByActiveRoleAndDeletedFalse(role)
                .stream()
                .map(User::getFcmToken)
                .filter(Objects::nonNull)
                .toList();
        return tokens.isEmpty() ? Collections.emptyList() : tokens;
    }


//    public List<String> collectFcmTokens(Roles role) {
//        List<String> tokens = userRolesRepo.findAllByRoleId(roleRepo.findByRoleNameAndDeletedFalse(role)
//                        .ifPresent(roleEntity -> roleEntity.getId()))
//                .map(UserRoles::getUserId).collect(Collectors.collectingAndThen(
//                        Collectors.toSet(),
//                        list -> userRepo.findAllByIdInAndDeletedFalse(list.stream().toList()).stream().map(User::getFcmToken).filter(Objects::nonNull).collect(Collectors.toList()
//                        )));
//
//        return tokens.isEmpty() ? Collections.emptyList() : tokens;
//    }
}
