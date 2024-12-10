/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.SaudaResponseDTO;
import com.upheadmanagment.millmitra.entity.BhaavBook;
import com.upheadmanagment.millmitra.entity.SaudaResponse;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.SaudaResponseRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

@Slf4j
@Service
public class NotificationService {
    @Autowired
    private MerchantRepo merchantRepo;
    @Autowired
    private SaudaResponseRepo saudaResponseRepo;

    @Async
    public void sendNotification(NotificationRequestType requestType, ArrayList<Long> merchantIds, BhaavBook bhaavBook) {
        if (requestType == NotificationRequestType.BROADCAST) {
            merchantRepo.findAll().forEach(merchant -> log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName()));
        } else if (requestType == NotificationRequestType.INDIVIDUAL) {
            merchantRepo.findAllById(merchantIds).forEach(merchant -> log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName()));
        } else {
            log.error("Invalid request type");
        }
    }

    @Async
    public void negotiationMassageSend(Long merchantId, Long saudaBook, SaudaResponse saudaResponse) {
        log.info("Sending negotiation message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName());
            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);

            saudaResponseRepo.save(saudaResponse);
        });
    }

    @Async
    public void sendApproveNotification(Long merchantId, SaudaResponse saudaResponse, SaudaResponseDTO saudaResponseDTO) {
        log.info("Sending approve message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            log.info("Sending notification to merchant: {}, Name : {}, Your Request will commited please try to deliver product with in this date. DeliveryDate: {}", merchant.getId(), merchant.getName(), saudaResponseDTO.getDeliveryDate());
            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            saudaResponseRepo.save(saudaResponse);
        });
    }

    @Async
    public void sendRejectNotification(Long merchantId, SaudaResponse saudaResponse) {
        log.info("Sending reject message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            log.info("Sending notification to merchant: {}, Name : {}, Your Request has been rejected", merchant.getId(), merchant.getName());
            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            saudaResponseRepo.save(saudaResponse);
        });
    }

    @Async
    public void sendNonActiveMassage(Long merchantId) {
        log.info("Sending non active message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            log.info("Sending notification to merchant: {}, Name : {}, Your Request Bhaav is not active any more", merchant.getId(), merchant.getName());
//            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
//            saudaResponseRepo.save(saudaResponse);
        });
    }
}
