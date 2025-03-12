/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.records.FireBaseRequestBody;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
public class FirebaseService {

    @Autowired
    @Qualifier("fireBaseAuth")
    private RestTemplate restTemplate;

    public JsonNode sendNotification() {
        FireBaseRequestBody requestBody = new FireBaseRequestBody(
                new FireBaseRequestBody.Message(
                        "millmitra",
                        new FireBaseRequestBody.Message.Notification("Broadcast Notification", "This notification for test")
                )
        );
        String url = "https://fcm.googleapis.com/v1/projects/mill-mitra/messages:send";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<FireBaseRequestBody> requestEntity = new HttpEntity<>(requestBody, headers);
        log.info("Sending request to Firebase API");
        ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
                JsonNode.class);
        log.info(responseEntity.getBody().toString());
        return responseEntity.getBody();
    }

}
