/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.records.PurchaseSupplier;
import com.upheadmanagment.millmitra.dto.records.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.entity.BhaavBook;
import com.upheadmanagment.millmitra.entity.BhaavResponse;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.event.WhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.SegmentationRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
public class NotificationServicePurchase {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;
    @Autowired
    private SaudaBookRepo saudaBookRepo;

    @Async // TODO: PENDING
    public void sendNetworkMessage(BhaavBookDTO bhaavBookDTO, BhaavBook bhaavBook, boolean isNotificationRequired, PurchaseSupplier purchaseSupplier) {
        List<Long> brokerIds = Objects.requireNonNullElse(purchaseSupplier.brokerIds(), List.of());
        List<Long> partyIds = Objects.requireNonNullElse(purchaseSupplier.PartyIds(), List.of());
        if (purchaseSupplier.segmentIds() != null && !purchaseSupplier.segmentIds().isEmpty()) {
            convertSegmentToEntity(brokerIds, partyIds, bhaavBookDTO);
        }
        WhatsAppNetworkMessageEvent event = new WhatsAppNetworkMessageEvent(
                this, bhaavBookDTO, bhaavBook, brokerIds, partyIds);
        applicationEventPublisher.publishEvent(event);
        if (isNotificationRequired)
            firebaseService.sendNotification(
                    "Base Price Sent To Network",
                    bhaavBookDTO.getCreatedUser().getFirstName() + " has broadcast bhaav of " + bhaavBookDTO.getPrice() + " for " + bhaavBookDTO.getStateName().getStateName(),
                    "dashboard",
                    Roles.PURCHASE_HEAD,
                    Map.of()
            );
    }

    @Async
    public void negotiationMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse) {
        WhatsAppNegotiationMessageEvent event = new WhatsAppNegotiationMessageEvent(this, sendTo, bhaavResponse);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendRejectMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse) {
        WhatsAppRejectMessageEvent event = new WhatsAppRejectMessageEvent(this, sendTo, bhaavResponse);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendApproveMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse, int truckNumber, BigDecimal price, LocalDateTime deliveryDate) {
        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build());
        WhatsAppApproveMessageEvent event = new WhatsAppApproveMessageEvent(this, sendTo, bhaavResponse, saudaBook, truckNumber, price, deliveryDate);
        applicationEventPublisher.publishEvent(event);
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

    private void convertSegmentToEntity(List<Long> brokerIds, List<Long> partyIds, BhaavBookDTO bhaavBookDTO) {
        segmentationRepo.findAllById(bhaavBookDTO.getSegmentIds()).forEach(segmentation -> {
            if (segmentation.isBrokerId()) {
                updateList(brokerIds, segmentation.getIds());
            } else {
                updateList(partyIds, segmentation.getIds());
            }
        });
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
