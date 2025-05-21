/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.entity.BhaavBook;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.SMSRecord;
import com.upheadmanagment.millmitra.entity.UserMill;
import com.upheadmanagment.millmitra.event.WhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.WhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Handles Purchase WhatsApp events and sends messages to brokers and parties.
 * This class listens to various Purchases WhatsApp events and sends messages to the respective brokers and parties using the WhatsApp API.
 */
@Slf4j
@Component
public class WhatsAppEventListener extends BaseService {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;
    @Qualifier("whatsAppTemplate")
    @Autowired
    private RestTemplate whatsAppTemplate;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private BhaavBookRepo bhaavBookRepo;

    /**
     * handleWhatsAppNetworkMessageEvent - Handles WhatsApp Network Message Event.
     * Sends network messages to brokers and parties using the WhatsApp API.
     * <p>
     * Logic:
     * - Retrieves or creates an SMS record for the given BhaavBook.
     * - Sends messages to brokers and parties with details like name, number, bhaav ID, price, location, and date.
     * - Updates the SMS record with broker and party IDs.
     *
     * @param event the WhatsAppNetworkMessageEvent containing details of the network message
     */
    @Async
    @EventListener
    public void handleWhatsAppNetworkMessageEvent(WhatsAppNetworkMessageEvent event) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavBook().getId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavBook().getId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());

        String requirementId = generateRequirementId(event.getBhaavBook().getId(), event.getBhaavBook().getCreatedAt());
        String location = Objects.nonNull(event.getBhaavBookDTO()) ? event.getBhaavBookDTO().getMills().stream().map(MillDTO::getMillName).collect(Collectors.joining(",")) : "--";
//        Objects.nonNull(event.getBhaavBookDTO()) ? Objects.nonNull(event.getBhaavBookDTO().getStateName()) ? StringUtils.hasLength(event.getBhaavBookDTO().getStateName().getStateName()) ? event.getBhaavBookDTO().getStateName().getStateName(): "--" : "--" : "--"
        String endPoint = "https://webhooks.botpe.in/webhook/67d5992d746dcfd84f62e346";
        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            String params = String.format("?name=%s&number=%s&bhavId=%s&bhaav=%s&location=%s&date=%s",
                    broker.getName(), broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                    requirementId, BigDecimalFormat.format(event.getBhaavBook().getPrice()), StringUtils.hasLength(location) ? location : "--", LocalDate.now()
            );
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);
            log.info("{}", endPoint + params);
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
            log.error("Response from WhatsApp API For Broker: {} Name: {}", responseEntity.getBody(), broker.getName());
        });
        partyRepo.findAllById(event.getPartyIds()).forEach(party -> {
            smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
//            log.info("Preparing individual massage for party: {}, Name: {}", party.getWhatsappNumber(), party.getName());
            String params = String.format("?name=%s&number=%s&bhavId=%s&bhaav=%s&location=%s&date=%s",
                    party.getName(), party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                    requirementId, BigDecimalFormat.format(event.getBhaavBook().getPrice()), StringUtils.hasLength(location) ? location : "--", LocalDate.now()
            );
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);
            log.info("{}", endPoint + params);
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
            log.error("Response from WhatsApp API For Party: {}, Name: {}", responseEntity.getBody(), party.getName());
        });
        log.info("Handled WhatsAppNetworkMessageEvent");

        smsRecordRepo.save(smsRecord);
    }

    /**
     * handleWhatsAppNegotiationMessageEvent - Handles WhatsApp Negotiation Message Event.
     * Sends negotiation messages to brokers and parties using the WhatsApp API.
     * <p>
     * Logic:
     * - Constructs negotiation message parameters based on the event details.
     * - Sends messages to brokers and parties with negotiation details like name, number, bhaav ID, truck quantity, and price.
     *
     * @param event the WhatsAppNegotiationMessageEvent containing negotiation details
     */
    @Async
    @EventListener
    public void handleWhatsAppNegotiationMessageEvent(WhatsAppNegotiationMessageEvent event) {
        String endPoint = "https://webhooks.botpe.in/webhook/67d71a80746dcfd84f6302f1";
        String requirementId = generateRequirementId(event.getBhaavResponse().getBhaavBookId(), event.getBhaavResponse().getCreatedAt());
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing negotiate massage for broker: {}, Name: {}, with price : {} ", broker.getWhatsappNumber(), broker.getName(), event.getBhaavResponse().getOfficerNegotiatedPrice());
                String params = String.format("?reason=nego&name=%s&number=%s&bhavId=%s&millQuoteTruck=%d&millQuotePrice=%s",
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        requirementId, event.getBhaavResponse().getOfficerNegotiatedTruck() == 0 ? event.getBhaavResponse().getBrokerRequestTruck() : event.getBhaavResponse().getOfficerNegotiatedTruck(),
                        BigDecimalFormat.format(
                                Objects.requireNonNullElse(event.getBhaavResponse().getOfficerNegotiatedPrice(),
                                        Objects.requireNonNullElse(event.getBhaavResponse().getBrokerRequestPrice(),
                                                Objects.requireNonNullElse(event.getBhaavResponse().getPriceBookBasePrice(), BigDecimal.ZERO))))
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("{}", endPoint + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API for Negotiate for broker : {}, Name : {}", responseEntity.getBody(), broker.getName());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                log.info("Preparing negotiate massage for party: {}, Name: {}, with price : {}", party.getWhatsappNumber(), party.getName(), event.getBhaavResponse().getOfficerNegotiatedPrice());
                String params = String.format("?reason=nego&name=%s&number=%s&bhavId=%s&millQuoteTruck=%d&millQuotePrice=%s",
                        party.getName(),
                        party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        requirementId, event.getBhaavResponse().getOfficerNegotiatedTruck() == 0 ? event.getBhaavResponse().getBrokerRequestTruck() : event.getBhaavResponse().getOfficerNegotiatedTruck(),
                        BigDecimalFormat.format(
                                Objects.requireNonNullElse(event.getBhaavResponse().getOfficerNegotiatedPrice(),
                                        Objects.requireNonNullElse(event.getBhaavResponse().getBrokerRequestPrice(),
                                                Objects.requireNonNullElse(event.getBhaavResponse().getPriceBookBasePrice(), BigDecimal.ZERO))))
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("{}", endPoint + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API for Negotiate: {}", responseEntity.getBody());
            });
        log.info("Handled WhatsAppNegotiationMessageEvent");
    }

    /**
     * handleWhatsAppRejectMessageEvent - Handles WhatsApp Reject Message Event.
     * Sends rejection messages to brokers and parties using the WhatsApp API.
     * <p>
     * Logic:
     * - Constructs rejection message parameters based on the event details.
     * - Sends messages to brokers and parties with rejection details like name and number.
     *
     * @param event the WhatsAppRejectMessageEvent containing rejection details
     */
    @Async
    @EventListener
    public void handleWhatsAppRejectMessageEvent(WhatsAppRejectMessageEvent event) {
        String endPoint = "https://webhooks.botpe.in/webhook/681b21881f9f7b05384366a7";
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Reject massage for broker: {}, Name: {}", broker.getWhatsappNumber(), broker.getName());
                String params = String.format("?reason=reject&number=%s&name=%s",
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        broker.getName()
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("{}", endPoint + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Response from WhatsApp API for Reject with broker {}: {}", broker.getName(), responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                log.info("Preparing Reject massage for party: {}, Name: {}", party.getWhatsappNumber(), party.getName());
                String params = String.format("?reason=reject&number=%s&name=%s",
                        party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        party.getName()
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("{}", endPoint + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Response from WhatsApp API for Reject with party {}: {}", party.getName(), responseEntity.getBody());
            });
        log.info("Handled WhatsAppRejectMessageEvent");
    }

    /**
     * handleWhatsAppApproveMessageEvent - Handles WhatsApp Approve Message Event.
     * Sends approval messages to brokers and parties using the WhatsApp API.
     * <p>
     * Logic:
     * - Retrieves or creates an SMS record for the given BhaavBook.
     * - Identifies the mill details and constructs approval message parameters.
     * - Sends messages to brokers and parties with approval details like name, number, sauda ID, truck quantity, and price.
     * - Updates the SMS record with broker and party IDs.
     *
     * @param event the WhatsAppApproveMessageEvent containing approval details
     */
    @Async
    @EventListener
    public void handleWhatsAppApproveMessageEvent(WhatsAppApproveMessageEvent event) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavResponse().getBhaavBookId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavResponse().getBhaavBookId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());
        BhaavBook bhaavBook = bhaavBookRepo.findById(event.getBhaavResponse().getBhaavBookId()).orElse(BhaavBook.builder().millIds(List.of()).build());
        List<Long> millIds = new ArrayList<>();
        if (Objects.nonNull(event.getBhaavResponse().getResponseBy())) {
            millIds = userMillRepo.findAllByUserIdAndDeletedFalse(event.getBhaavResponse().getResponseBy()).stream().filter(Objects::nonNull).map(UserMill::getMillId).toList();
        }
        List<Long> commonMills = millIds.stream().filter(millId -> bhaavBook.getMillIds().stream().anyMatch(mill -> mill.equals(millId))).toList();
        String millName;
        String millAddress;
        Mill mill = millRepo.findAllById(commonMills).stream().filter(Objects::nonNull).collect(Collectors.collectingAndThen(
                Collectors.toList(), list -> list.isEmpty() ? null : list.get(0)
        ));
        if (Objects.nonNull(super.mapFromMillEntity(mill))) {
            millName = mill.getMillName();
            millAddress = mill.getMillAddress();
        } else {
            millName = "--";
            millAddress = "--";
        }
        String endPoint = "https://webhooks.botpe.in/webhook/67d71a80746dcfd84f6302f1";
        if (Objects.nonNull(mill) && Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Commit massage for broker: {}, Name: {}, with sauda id : {}", broker.getWhatsappNumber(), broker.getName(), event.getSaudaBook().getSaudaId());
                String params = String.format("?name=%s&number=%s&reason=%s&expectedDelivery=%s&millAddress=%s&mill=%s&saudaId=%s&finalTruckQuantity=%d&finalQuotePrice=%s",
                        broker.getName(), broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        "accepted", Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)),
                        millAddress, millName, event.getSaudaBook().getSaudaId(), event.getTruckNumber(), event.getPrice() + "/quintal"
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("{}", endPoint + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Response from WhatsApp API for Approve with Broker {}: {}", broker.getName(), responseEntity.getBody());

                if (!smsRecord.getBrokerIds().contains(event.getSendTo().brokerId())) {
                    smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), event.getSendTo().brokerId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                log.info("Preparing Commit massage for party: {}, Name: {} with sauda id : {}", party.getWhatsappNumber(), party.getName(), event.getSaudaBook().getSaudaId());
                String params = String.format("?name=%s&number=%s&reason=%s&expectedDelivery=%s&millAddress=%s&mill=%s&saudaId=%s&finalTruckQuantity=%d&finalQuotePrice=%s",
                        party.getName(), party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        "accepted", Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)),
                        millAddress, millName, event.getSaudaBook().getSaudaId(), event.getTruckNumber(), event.getPrice() + "/quintal"
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("{}", endPoint + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Response from WhatsApp API for Approve with name {} : {}", party.getName(), responseEntity.getBody());
                if (!smsRecord.getPartiesIds().contains(event.getSendTo().partyId())) {
                    smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), event.getSendTo().partyId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        log.info("Handled WhatsAppApproveMessageEvent");
    }

    /**
     * updateList - Updates the list of IDs by adding a new ID.
     * Ensures that the list remains unique.
     * <p>
     * Logic:
     * - Converts the list to a HashSet to ensure uniqueness.
     * - Adds the new ID to the set and converts it back to a list.
     *
     * @param brokerIds the existing list of IDs
     * @param brokerId  the new ID to be added
     * @return a list containing unique IDs
     */
    private List<Long> updateList(List<Long> brokerIds, Long brokerId) {
        HashSet<Long> brokerIdSet = new HashSet<>(brokerIds); // Ensure uniqueness
        System.out.println(brokerIdSet);
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }

//    private String generateRequirementId(Long id, LocalDateTime createDateTime) {
//        String idString = String.valueOf(id);
//        String dateString = createDateTime.format(DateTimeFormatter.ofPattern("yyMMdd"));
//        return "REQ" + dateString + idString;
//    }

}
