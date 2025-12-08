/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.helper.firebase;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;
import java.util.StringJoiner;

public record GenericBodyWithToken(Message message) {

    public static GenericBodyWithToken of(
            String token,
            Notification notification,
            AndroidBody data) {
        Android android = new Android(new AndroidNotification("TOP_STORY_ACTIVITY"));
        Apns apns = new Apns(new ApnsPayload(new Aps("NEW_MESSAGE_CATEGORY")));
        Message message = new Message(token, notification, data, android, apns);
        return new GenericBodyWithToken(message);
    }

    public record Message(
            String token,
            Notification notification,
            AndroidBody data,
            Android android,
            Apns apns
    ) {
    }

    public record Notification(String title, String body) {
    }

    public record AndroidBody(
            String rootName,
            @JsonInclude(JsonInclude.Include.NON_NULL)
            Integer index,
            Map<String, String> body
    ) {
        @Override
        public String toString() {
            StringJoiner joiner = new StringJoiner(", ", "AndroidBody[", "]");
            joiner.add("rootName=" + rootName);
            joiner.add("index=" + index);

            if (body != null) {
                body.forEach((key, value) -> joiner.add(key + "=" + value));
            }
            return joiner.toString();
        }
    }

    public record Android(AndroidNotification notification) {
    }

    public record AndroidNotification(String click_action) {
    }

    public record Apns(ApnsPayload payload) {
    }

    public record ApnsPayload(Aps aps) {
    }

    public record Aps(String category) {
    }
}
