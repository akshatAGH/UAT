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
import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.entity.SaudaResponse;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.SMSRecordRepo;
import com.upheadmanagment.millmitra.repository.SaudaResponseRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class NotificationService {
    @Autowired
    private MerchantRepo merchantRepo;
    @Autowired
    private SaudaResponseRepo saudaResponseRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;

    @Async
    public void sendNotification(NotificationRequestType requestType, ArrayList<Long> merchantIds, BhaavBook bhaavBook) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBook.getId()).orElse(SMSRecord.builder().bhaavId(bhaavBook.getId()).merchantIds(new ArrayList<>()).build());
        if (requestType == NotificationRequestType.BROADCAST) {
            merchantRepo.findAll().forEach(merchant -> {
                        if (!smsRecord.getMerchantIds().contains(merchant.getId())) {
                            smsRecord.getMerchantIds().add(merchant.getId());
                        }
                        log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName());
                    }
            );
        } else if (requestType == NotificationRequestType.INDIVIDUAL) {
            merchantRepo.findAllById(merchantIds).forEach(merchant -> {
                if (!smsRecord.getMerchantIds().contains(merchant.getId())) {
                    smsRecord.getMerchantIds().add(merchant.getId());
                }
                log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName());
            });
        } else {
            log.error("Invalid request type");
        }
        smsRecordRepo.save(smsRecord);
    }

    @Async
    public void negotiationMassageSend(Long merchantId, Long saudaBook, SaudaResponse saudaResponse) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(saudaResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(saudaResponse.getBhaavBookId()).merchantIds(new ArrayList<>()).build());
        log.info("Sending negotiation message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            if (!smsRecord.getMerchantIds().contains(merchant.getId())) {
                smsRecord.getMerchantIds().add(merchant.getId());
            }
            log.info("Sending notification to merchant: {}, Name : {}", merchant.getId(), merchant.getName());
            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);

            saudaResponseRepo.save(saudaResponse);
            smsRecordRepo.save(smsRecord);
        });
    }

    @Async
    public void sendApproveNotification(Long merchantId, SaudaResponse saudaResponse, SaudaResponseDTO saudaResponseDTO) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(saudaResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(saudaResponse.getBhaavBookId()).merchantIds(new ArrayList<>()).build());
        log.info("Sending approve message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            if (!smsRecord.getMerchantIds().contains(merchant.getId())) {
                smsRecord.getMerchantIds().add(merchant.getId());
            }
            log.info("Sending notification to merchant: {}, Name : {}, Your Request will commited please try to deliver product with in this date. DeliveryDate: {}", merchant.getId(), merchant.getName(), saudaResponseDTO.getDeliveryDate());
            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            saudaResponseRepo.save(saudaResponse);
            smsRecordRepo.save(smsRecord);
        });
    }

    @Async
    public void sendRejectNotification(Long merchantId, SaudaResponse saudaResponse) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(saudaResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(saudaResponse.getBhaavBookId()).merchantIds(new ArrayList<>()).build());
        log.info("Sending reject message to merchant: {}", merchantId);
        merchantRepo.findById(merchantId).ifPresent(merchant -> {
            if (!smsRecord.getMerchantIds().contains(merchant.getId())) {
                smsRecord.getMerchantIds().add(merchant.getId());
            }
            log.info("Sending notification to merchant: {}, Name : {}, Your Request has been rejected", merchant.getId(), merchant.getName());
            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            saudaResponseRepo.save(saudaResponse);
            smsRecordRepo.save(smsRecord);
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
