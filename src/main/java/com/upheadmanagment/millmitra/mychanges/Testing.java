/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.mychanges;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.service.FirebaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.UserInformationFromCache;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/mill-mitra/test")
@Tag(name = "Testing APIs")
public class Testing {

    @Autowired
    private UserInformationFromCache userService;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private TestingService timeFormatRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private FirebaseService firebaseService;

    @GetMapping
    public ResponseEntity<Object> Test(
            @RequestBody testRecord request
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(firebaseService.sendIndividualNotification(request.title(), request.description(), request.role, request.rootName(), request.fcmToken(), request.requestBody()));
//        return new ResponseEntity<>(response, HttpStatus.OK);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/test")
    public ResponseEntity<Object> Test2(@RequestBody JsonNode request) {
        log.info(request.toString());
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
//        response.setData(timeFormatRepo.test());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    public record testRecord(
            String title, String description, Roles role, String rootName, String fcmToken,
            Map<String, String> requestBody
    ) {
    }
}

@Service
class TestingService {

    public Object test() {
//        String input = "07 am - 08 am";
        String input = null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh a");

        String[] array = input.split("\\s*-\\s*");
        String fromHour = array[0].trim();
        String toHour = array[1].trim();

        LocalTime fromTime = LocalTime.parse(fromHour, formatter).withMinute(0).withSecond(0);
        LocalTime toTime = LocalTime.parse(toHour, formatter).withMinute(0).withSecond(0);

        return Map.of(
                "fromTime", String.valueOf(fromTime),
                "toTime", String.valueOf(toTime)
        );
    }
}
