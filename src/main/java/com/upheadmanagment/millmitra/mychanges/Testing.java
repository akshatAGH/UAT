/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.mychanges;

import com.upheadmanagment.millmitra.annotation.DynamicScheduler;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.service.FirebaseService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@RestController
@RequestMapping("/api/mill-mitra/test")
@Tag(name = "Testing APIs")
public class Testing {

    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private TestingService testingService;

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

    @PostMapping("/updateCron")
    public String updateCron(@RequestParam String newCron) {
        testingService.scheduleTask(newCron);
        return "Cron expression updated to: " + newCron;
    }

    public record testRecord(
            String title, String description, Roles role, String rootName, String fcmToken,
            Map<String, String> requestBody
    ) {
    }
}

@Service
class TestingService {


    @Autowired
    private TaskScheduler taskScheduler;

    private ScheduledFuture<?> scheduledFuture;

    //    @PostConstruct
    public void startScheduledTask() {
        String cron = getCronExpression();
        scheduleTask(cron);
    }

    @DynamicScheduler(value = SchedulerPropertyEnum.NONE)
    public void scheduleTask(String cron) {
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
        }
        scheduledFuture = taskScheduler.schedule(this::sendProductionEntryNotification, new CronTrigger(cron));
    }

    public void sendProductionEntryNotification() {
        try {
            System.out.println("Notification sent at: " + System.currentTimeMillis());
        } catch (Exception e) {
            e.fillInStackTrace();
        }
    }

    public String getCronExpression() {
        return "0 0/1 * * * ?"; // Make a response in every minute
    }

}
