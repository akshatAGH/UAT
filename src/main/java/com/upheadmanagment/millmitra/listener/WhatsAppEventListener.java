/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.event.WhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
import com.upheadmanagment.millmitra.repository.PartyRepo;
import com.upheadmanagment.millmitra.repository.SMSRecordRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
public class WhatsAppEventListener {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;

    @Async
    @EventListener
    public void handleWhatsAppNetworkMessageEvent(WhatsAppNetworkMessageEvent event) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavBook().getId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavBook().getId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());

        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            log.info("Preparing individual massage for broker: {}, Name: {}", broker.getWhatsappNumber(), broker.getName());
        });
        partyRepo.findAllById(event.getPartyIds()).forEach(party -> {
            smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
            log.info("Preparing individual massage for party: {}, Name: {}", party.getWhatsappNumber(), party.getName());
        });
        log.info("Handled WhatsAppNetworkMessageEvent");

        smsRecordRepo.save(smsRecord);
    }

    @Async
    @EventListener
    public void handleWhatsAppNegotiationMessageEvent(WhatsAppNegotiationMessageEvent event) {
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing negotiate massage for broker: {}, Name: {}, with price : {} ", broker.getWhatsappNumber(), broker.getName(), event.getBhaavResponse().getOfficerNegotiatedPrice());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                log.info("Preparing negotiate massage for party: {}, Name: {}, with price : {}", party.getWhatsappNumber(), party.getName(), event.getBhaavResponse().getOfficerNegotiatedPrice());
            });
        log.info("Handled WhatsAppNegotiationMessageEvent");
    }

    @Async
    @EventListener
    public void handleWhatsAppRejectMessageEvent(WhatsAppRejectMessageEvent event) {
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Reject massage for broker: {}, Name: {}", broker.getWhatsappNumber(), broker.getName());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                log.info("Preparing Reject massage for party: {}, Name: {}", party.getWhatsappNumber(), party.getName());
            });
        log.info("Handled WhatsAppRejectMessageEvent");
    }

    @Async
    @EventListener
    public void handleWhatsAppApproveMessageEvent(WhatsAppApproveMessageEvent event) {
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Commit massage for broker: {}, Name: {}, with sauda id : {}", broker.getWhatsappNumber(), broker.getName(), event.getSaudaBook().getSaudaId());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                log.info("Preparing Commit massage for party: {}, Name: {} with sauda id : {}", party.getWhatsappNumber(), party.getName(), event.getSaudaBook().getSaudaId());
            });
        log.info("Handled WhatsAppApproveMessageEvent");
    }
    
    private List<Long> updateList(List<Long> brokerIds, Long brokerId) {
        HashSet<Long> brokerIdSet = new HashSet<>(brokerIds); // Ensure uniqueness
        System.out.println(brokerIdSet);
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }
}
