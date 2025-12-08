/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.dto.helper.firebase;

import com.google.firebase.messaging.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GenericMulticastMessage {
    private List<String> token;
    private Notification notification;
    private Map<String, String> data;
    private AndroidConfig android;
    private ApnsConfig apns;

    public static GenericMulticastMessage of(List<String> token, Notification notification, Map<String, String> data) {
        return GenericMulticastMessage.builder()
                .token(token)
                .notification(notification)
                .data(data)
                .android(
                        AndroidConfig.builder()
                                .setNotification(AndroidNotification.builder()
                                        .setClickAction("TOP_STORY_ACTIVITY")
                                        .build())
                                .build()
                )
                .apns(
                        ApnsConfig.builder()
                                .setAps(Aps.builder()
                                        .setCategory("NEW_MESSAGE_CATEGORY")
                                        .build())
                                .build()
                )
                .build();
    }

    public MulticastMessage toFirebaseMessage() {
        return MulticastMessage.builder()
                .addAllTokens(token)
                .setNotification(this.notification)
                .putAllData(this.data)
                .setAndroidConfig(this.android)
                .setApnsConfig(this.apns)
                .build();
    }
}
