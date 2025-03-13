/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.BhaavResponseDTO;
import com.upheadmanagment.millmitra.entity.BhaavBook;
import com.upheadmanagment.millmitra.entity.BhaavResponse;
import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

// TODO: Spring Events
@Slf4j
@Service
public class NotificationServicePurchase {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private BhaavResponseRepo bhaavResponseRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private UserAuthProvider userAuthProvider;

    // Segment Process Done
    @Async
    public void sendNotification(BhaavBookDTO bhaavBookDTO, BhaavBook bhaavBook, boolean isNotificationRequired) {
//        NotificationRequestType requestType = NotificationRequestType.valueOf(bhaavBookDTO.getRequestType());
        NotificationRequestType requestType = NotificationRequestType.INDIVIDUAL;
        ArrayList<Long> brokerIds = new ArrayList<>(bhaavBookDTO.getBrokerIds());
        ArrayList<Long> partyIds = new ArrayList<>(bhaavBookDTO.getPartyIds());
        if (bhaavBookDTO.getSegmentIds() != null && !bhaavBookDTO.getSegmentIds().isEmpty()) {
            convertSegmentToEntity(brokerIds, partyIds, bhaavBookDTO);
        }
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBook.getId()).orElse(SMSRecord.builder().bhaavId(bhaavBook.getId())
                .brokerIds(new ArrayList<>())
                .partiesIds(new ArrayList<>()).build());
        if (requestType == NotificationRequestType.BROADCAST) {
            brokerRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse().forEach(broker -> {
                        smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
                        log.info("Sending notification to broker: {}, Name : {} from sendNotification", broker.getId(), broker.getName());
                    }
            );
            partyRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse().forEach(party -> {
                smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
                log.info("Sending notification to party: {}, Name : {} from sendNotification", party.getId(), party.getName());
            });
        } else if (requestType == NotificationRequestType.INDIVIDUAL) {
            brokerRepo.findAllById(brokerIds).forEach(broker -> {
                smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
                log.info("Sending Individual notification to broker: {}, Name : {}", broker.getId(), broker.getName());
            });
            partyRepo.findAllById(partyIds).forEach(party -> {
                smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
                log.info("Sending Individual notification to party: {}, Name : {}", party.getId(), party.getName());
            });
        } else {
            log.error("Invalid request type");
        }

        if (isNotificationRequired)
            firebaseService.sendNotification(
                    "Base Price Sent To Network",
                    bhaavBookDTO.getCreatedUser().getFirstName() + " has broadcast bhaav of " + bhaavBookDTO.getPrice() + " for " + bhaavBookDTO.getStateName().getStateName(),
                    "dashboard",
                    Roles.PURCHASE_HEAD,
                    Map.of()
            );
        smsRecordRepo.save(smsRecord);
    }

    @Async // TODO: PENDING
    public void negotiationMassageSend(Long brokerId, Long saudaBook, BhaavResponse bhaavResponse) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(bhaavResponse.getBhaavBookId()).brokerIds(new ArrayList<>()).build());
        log.info("Sending negotiation message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            log.info("Sending notification to broker: {}, Name : {}", broker.getId(), broker.getName());
            bhaavResponse.setSendMassageStatus(MassageStatus.SUCCESS);

            bhaavResponseRepo.save(bhaavResponse);
            smsRecordRepo.save(smsRecord);
        });
    }

    @Async
    public void sendApproveNotification(BhaavResponse bhaavResponse, BhaavResponseDTO bhaavResponseDTO) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavResponse.getBhaavBookId())
                .orElse(SMSRecord.builder().bhaavId(bhaavResponse.getBhaavBookId())
                        .partiesIds(new ArrayList<>())
                        .brokerIds(new ArrayList<>()).build());
        if (bhaavResponse.getBrokerId() != null)
            brokerRepo.findById(bhaavResponse.getBrokerId()).ifPresent(broker -> {
                smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
                log.info("Sending notification to broker: {}, Name : {}, Your Request will commited please try to deliver product with in this date. DeliveryDate: {}", broker.getId(), broker.getName(), bhaavResponseDTO.getDeliveryDate());
                bhaavResponseRepo.updateSendSMSStatus(bhaavResponse.getId(), MassageStatus.SUCCESS);
                smsRecordRepo.save(smsRecord);
            });
        else if (bhaavResponse.getPartyId() != null)
            partyRepo.findById(bhaavResponse.getPartyId()).ifPresent(party -> {
                smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
                log.info("Sending notification to party: {}, Name : {}, Your Request will commited please try to deliver product with in this date. DeliveryDate: {}", party.getId(), party.getName(), bhaavResponseDTO.getDeliveryDate());
                bhaavResponseRepo.updateSendSMSStatus(bhaavResponse.getId(), MassageStatus.SUCCESS);
                smsRecordRepo.save(smsRecord);
            });
    }

    @Async // TODO: PENDING
    public void sendRejectNotification(Long brokerId, BhaavResponse bhaavResponse) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavResponse.getBhaavBookId()).orElse(SMSRecord.builder().bhaavId(bhaavResponse.getBhaavBookId()).brokerIds(new ArrayList<>()).build());
        log.info("Sending reject message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            log.info("Sending notification to broker: {}, Name : {}, Your Request has been rejected", broker.getId(), broker.getName());
            bhaavResponse.setSendMassageStatus(MassageStatus.SUCCESS);
            bhaavResponseRepo.save(bhaavResponse);
            smsRecordRepo.save(smsRecord);
        });

    }

    @Async // TODO: PENDING
    public void sendNonActiveMassage(Long brokerId) {
        log.info("Sending non active message to broker: {}", brokerId);
        brokerRepo.findById(brokerId).ifPresent(broker -> {
            log.info("Sending notification to broker: {}, Name : {}, Your Request Bhaav is not active any more", broker.getId(), broker.getName());
//            saudaResponse.setSendMassageStatus(MassageStatus.SUCCESS);
//            saudaResponseRepo.save(saudaResponse);
        });
    }

    private void convertSegmentToEntity(ArrayList<Long> brokerIds, ArrayList<Long> partyIds, BhaavBookDTO bhaavBookDTO) {
        segmentationRepo.findAllById(bhaavBookDTO.getSegmentIds()).forEach(segmentation -> {
            if (segmentation.isBrokerId()) {
                updateList(brokerIds, segmentation.getIds());
            } else {
                updateList(partyIds, segmentation.getIds());
            }
        });
    }

    private List<Long> updateList(List<Long> brokerIds, Long brokerId) {
        HashSet<Long> brokerIdSet = new HashSet<>(brokerIds); // Ensure uniqueness
        System.out.println(brokerIdSet);
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }

    private void updateList(List<Long> originalIds, List<Long> newIds) {
        if (newIds == null && originalIds == null) {
        } else if (newIds == null) {
        } else if (originalIds == null) {
            throw new IllegalArgumentException("Original list cannot be null when new list is provided.");
        } else {
            HashSet<Long> idSet = new HashSet<>(originalIds);
            idSet.addAll(newIds);
            originalIds.clear();
            originalIds.addAll(idSet);
        }
    }
}
