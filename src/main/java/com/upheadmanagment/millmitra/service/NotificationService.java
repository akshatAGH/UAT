/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.SaudaResponseDTO;
import com.upheadmanagment.millmitra.entity.BhaavBook;
import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.entity.BhaavResponse;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
import com.upheadmanagment.millmitra.repository.SMSRecordRepo;
import com.upheadmanagment.millmitra.repository.SaudaResponseRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class NotificationService {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private SaudaResponseRepo saudaResponseRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;

    @Async
    public void sendNotification(BhaavBookDTO bhaavBookDTO, BhaavBook bhaavBook) {
        NotificationRequestType requestType = NotificationRequestType.valueOf(bhaavBookDTO.getRequestType());
        ArrayList<Long> brokerIds = new ArrayList<>(bhaavBookDTO.getBrokerIds());
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBook.getId()).orElse(SMSRecord.builder().bhaavId(bhaavBook.getId()).brokerIds(new ArrayList<>()).build());
        if (requestType == NotificationRequestType.BROADCAST) {
            brokerRepo.findAll().forEach(broker -> {
                        smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
                        log.info("Sending notification to broker: {}, Name : {}", broker.getId(), broker.getName());
                    }
            );
        } else if (requestType == NotificationRequestType.INDIVIDUAL) {
            brokerRepo.findAllById(brokerIds).forEach(broker -> {
                smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
                log.info("Sending notification to broker: {}, Name : {}", broker.getId(), broker.getName());
            });
        } else {
            log.error("Invalid request type");
        }
        smsRecordRepo.save(smsRecord);
    }

    @Async
    public void negotiationMassageSend(Long brokerId, Long saudaBook, BhaavResponse bhaavResponse) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(bhaavResponse.getBhaavBookId()).brokerIds(new ArrayList<>()).build());
        log.info("Sending negotiation message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            log.info("Sending notification to broker: {}, Name : {}", broker.getId(), broker.getName());
            bhaavResponse.setSendMassageStatus(MassageStatus.SUCCESS);

            saudaResponseRepo.save(bhaavResponse);
            smsRecordRepo.save(smsRecord);
        });
    }

    @Async
    public void sendApproveNotification(Long brokerId, BhaavResponse bhaavResponse, SaudaResponseDTO saudaResponseDTO) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(bhaavResponse.getBhaavBookId()).brokerIds(new ArrayList<>()).build());
        log.info("Sending approve message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            log.info("Sending notification to broker: {}, Name : {}, Your Request will commited please try to deliver product with in this date. DeliveryDate: {}", broker.getId(), broker.getName(), saudaResponseDTO.getDeliveryDate());
            bhaavResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            saudaResponseRepo.save(bhaavResponse);
            smsRecordRepo.save(smsRecord);
        });
    }

    @Async
    public void sendRejectNotification(Long brokerId, BhaavResponse bhaavResponse) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(bhaavResponse.getBhaavBookId()).brokerIds(new ArrayList<>()).build());
        log.info("Sending reject message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            log.info("Sending notification to broker: {}, Name : {}, Your Request has been rejected", broker.getId(), broker.getName());
            bhaavResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            saudaResponseRepo.save(bhaavResponse);
            smsRecordRepo.save(smsRecord);
        });

    }

    @Async
    public void sendNonActiveMassage(Long brokerId) {
        log.info("Sending non active message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            log.info("Sending notification to broker: {}, Name : {}, Your Request Bhaav is not active any more", broker.getId(), broker.getName());
//            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
//            saudaResponseRepo.save(saudaResponse);
        });
    }

    private List<Long> updateList(List<Long> brokerIds, Long brokerId) {
        HashSet<Long> brokerIdSet = new HashSet<>(brokerIds); // Ensure uniqueness
        System.out.println(brokerIdSet);
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }
}
