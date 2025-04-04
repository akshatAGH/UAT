/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Notification;
import com.upheadmanagment.millmitra.dto.firebase.GenericMessage;
import com.upheadmanagment.millmitra.dto.firebase.GenericMulticastMessage;
import com.upheadmanagment.millmitra.entity.User;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.repository.UserRepo;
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

    public List<String> collectFcmTokens(Roles role) {
        List<String> tokens = userRepo.findAllByActiveRoleAndDeletedFalse(role)
                .stream()
                .map(User::getFcmToken)
                .filter(Objects::nonNull)
                .toList();
        return tokens.isEmpty() ? Collections.emptyList() : tokens;
    }


//    public List<String> collectFcmTokens(Roles role) {
//        return userRepo.findAllByActiveRoleAndDeletedFalse(
//                role
//        ).stream().map(User::getFcmToken).toList();
////        return userRolesRepo.findAllByRoleId(roleRepo.findByRoleNameAndDeletedFalse(role)
////                        .orElseThrow(() -> new AppException("role not found")).getId()).stream()
////                .map(UserRoles::getUserId).collect(Collectors.collectingAndThen(
////                        Collectors.toSet(),
////                        list -> userRepo.findAllByIdInAndDeletedFalse(list.stream().toList()).stream().map(User::getFcmToken).filter(Objects::nonNull).collect(Collectors.toList()
////                        )));
//    }
}
