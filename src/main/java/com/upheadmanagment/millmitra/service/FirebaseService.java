/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.firebase.GenericBodyWithToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Service
public class FirebaseService {

    @Value("${firebase.send.url}")
    private String sendUrl;

    @Autowired
    @Qualifier("fireBaseAuth")
    private RestTemplate restTemplate;

    public Object sendNotification() {
        GenericBodyWithToken requestBody = GenericBodyWithToken.of(
                "dK7sXl5lToKcsh-e1K_p-f:APA91bFVN9eXVWMW04r417wITwZm44_p63OZHYjiKAXk58lWVbNn5bPUHcTpnYhlVSLSguixfKN7rDWnfXlukCK903BlBB_6C1bZULfKaEMgKQa9_01r0jo",
                new GenericBodyWithToken.Notification("Approve Request", "Test Body"),
                new GenericBodyWithToken.AndroidBody("dashboard", 1, Map.of())
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<GenericBodyWithToken> requestEntity = new HttpEntity<>(requestBody, headers);
        log.info("Sending request to Firebase API");
        log.info("Request Body: {}", requestBody);
        ResponseEntity<JsonNode> responseEntity = restTemplate.exchange(sendUrl, HttpMethod.POST, requestEntity,
                JsonNode.class);
        log.info(responseEntity.getBody().asText());


        return responseEntity.getBody();
//        return requestEntity.getBody();

    }

}
