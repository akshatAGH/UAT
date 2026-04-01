/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.notification;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.PurchaseSupplier;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavBookDTO;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.event.purchase.*;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.utils.ListUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
public class NotificationServicePurchase {
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private MailSender mailSender;
    @Autowired
    private StateRepo stateRepo;

    /**
     * sendNetworkMessage - Sends a network message and optionally a notification.
     * Logic: Publishes a WhatsApp network message event and sends a notification if required.
     *
     * @param bhaavBookDTO           The BhaavBookDTO object containing details of the bhaav book.
     * @param bhaavBook              The BhaavBook entity associated with the message.
     * @param isNotificationRequired A boolean indicating if a notification is required.
     * @param purchaseSupplier       The PurchaseSupplier object containing supplier details.
     */
    @Async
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

    /**
     * negotiationMassageSend - Sends a negotiation message.
     * Logic: Publishes a WhatsApp negotiation message event.
     *
     * @param sendTo        The PurchaseSuppliersId object representing the recipient.
     * @param bhaavResponse The BhaavResponse entity containing response details.
     */
    @Async
    public void negotiationMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse) {
        WhatsAppNegotiationMessageEvent event = new WhatsAppNegotiationMessageEvent(this, sendTo, bhaavResponse);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendRejectMassageSend - Sends a rejection message.
     * Logic: Publishes a WhatsApp rejection message event.
     *
     * @param sendTo        The PurchaseSuppliersId object representing the recipient.
     * @param bhaavResponse The BhaavResponse entity containing response details.
     */
    @Async
    public void sendRejectMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse) {
        WhatsAppRejectMessageEvent event = new WhatsAppRejectMessageEvent(this, sendTo, bhaavResponse);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendApproveMassageSend - Sends an approval message.
     * Logic: Publishes a WhatsApp approval message event with additional details like truck number, price, and delivery date.
     * Also sends an email notification to the broker/party.
     *
     * @param sendTo        The PurchaseSuppliersId object representing the recipient.
     * @param bhaavResponse The BhaavResponse entity containing response details.
     * @param truckNumber   The number of trucks approved.
     * @param price         The approved price.
     * @param deliveryDate  The delivery date for the approved transaction.
     */
    @Async
    public void sendApproveMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse, int truckNumber, BigDecimal price, LocalDateTime deliveryDate) {
        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build());

        // Send WhatsApp notification
        WhatsAppApproveMessageEvent event = new WhatsAppApproveMessageEvent(this, sendTo, bhaavResponse, saudaBook, truckNumber, price, deliveryDate);
        applicationEventPublisher.publishEvent(event);

        // Send Email notification
        sendPurchaseSaudaEmail(sendTo, saudaBook, truckNumber, price, deliveryDate);
    }

    /**
     * sendDirectApproveMassageSend - Sends an approval message.
     * Logic: Publishes a WhatsApp approval message event with additional details like truck number, price, and delivery date.
     * Also sends an email notification to the broker/party.
     *
     * @param sendTo        The PurchaseSuppliersId object representing the recipient.
     * @param bhaavResponse The BhaavResponse entity containing response details.
     * @param truckNumber   The number of trucks approved.
     * @param price         The approved price.
     * @param deliveryDate  The delivery date for the approved transaction.
     */
    @Async
    public void sendDirectApproveMassageSend(PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse, int truckNumber, BigDecimal price, LocalDateTime deliveryDate, String saudaId, Long millId) {
        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build());

        // Send WhatsApp notification
        WhatsAppDirectApproveMessageEvent event = new WhatsAppDirectApproveMessageEvent(this, sendTo, bhaavResponse, saudaBook, truckNumber, price, deliveryDate, millId, saudaId);
        applicationEventPublisher.publishEvent(event);

        // Send Email notification
        sendPurchaseSaudaEmail(sendTo, saudaBook, truckNumber, price, deliveryDate);
    }

    /**
     * sendPurchaseSaudaEmail - Sends email notification for purchase sauda creation.
     * Logic: Retrieves broker/party details and sends an email with sauda information.
     *
     * @param sendTo       The PurchaseSuppliersId object representing the recipient.
     * @param saudaBook    The SaudaBook entity containing sauda details.
     * @param truckNumber  The number of trucks.
     * @param price        The price per quintal.
     * @param deliveryDate The expected delivery date.
     */
    private void sendPurchaseSaudaEmail(PurchaseSuppliersId sendTo, SaudaBook saudaBook, int truckNumber, BigDecimal price, LocalDateTime deliveryDate) {
        try {
            String stateName = stateRepo.findById(Objects.requireNonNullElse(saudaBook.getState(), 0L))
                    .map(state -> state.getStateName())
                    .orElse("--");

            // Mill name - using a default value since bhaav book context would need additional lookup
            final String millName = "Mill Mitra";

            if (Objects.nonNull(sendTo.brokerId())) {
                brokerRepo.findById(sendTo.brokerId()).ifPresent(broker ->
                        mailSender.sendPurchaseSaudaCreationEmail(
                                broker.getEmail(),
                                broker.getName(),
                                saudaBook.getSaudaId(),
                                truckNumber,
                                price,
                                stateName,
                                millName,
                                deliveryDate
                        )
                );
            }

            if (Objects.nonNull(sendTo.partyId())) {
                partyRepo.findById(sendTo.partyId()).ifPresent(party ->
                        mailSender.sendPurchaseSaudaCreationEmail(
                                party.getEmail(),
                                party.getName(),
                                saudaBook.getSaudaId(),
                                truckNumber,
                                price,
                                stateName,
                                millName,
                                deliveryDate
                        )
                );
            }
        } catch (Exception e) {
            log.error("Error sending purchase sauda email notification: {}", e.getMessage(), e);
        }
    }

    /**
     * convertSegmentToEntity - Converts segment IDs to broker and party IDs.
     * Logic: Updates broker and party ID lists based on segmentation data.
     *
     * @param brokerIds    The list of broker IDs to be updated.
     * @param partyIds     The list of party IDs to be updated.
     * @param bhaavBookDTO The BhaavBookDTO object containing segment IDs.
     */
    private void convertSegmentToEntity(List<Long> brokerIds, List<Long> partyIds, BhaavBookDTO bhaavBookDTO) {
        segmentationRepo.findAllById(bhaavBookDTO.getSegmentIds()).forEach(segmentation -> {
            if (segmentation.isBrokerId()) {
                updateList(brokerIds, segmentation.getIds());
            } else {
                updateList(partyIds, segmentation.getIds());
            }
        });
    }

    /**
     * updateList - Updates a list with new IDs.
     * Logic: Merges the original list with new IDs.
     *
     * @param originalIds The original list of IDs to be updated.
     * @param newIds      The new list of IDs to be added.
     */
    private void updateList(List<Long> originalIds, List<Long> newIds) {
        ListUtils.updateList(originalIds, newIds);
    }
}
