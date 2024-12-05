/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class NotificationService {
    @Autowired
    private MerchantRepo merchantRepo;

    @Async
    public void sendNotification(NotificationRequestType requestType, ArrayList<Long> merchantIds) {
        if (requestType == NotificationRequestType.BROADCAST) {
            merchantRepo.findAll().forEach(merchant -> log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName()));
        } else if (requestType == NotificationRequestType.INDIVIDUAL) {
            merchantRepo.findAllById(merchantIds).forEach(merchant -> log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName()));
        } else {
            log.error("Invalid request type");
        }
    }
}
