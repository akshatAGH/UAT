/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.notification.SMSRecord;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import com.upheadmanagment.millmitra.event.purchase.*;
import com.upheadmanagment.millmitra.repository.auth.UserMillRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.BhaavBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SMSRecordRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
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
    private final String WHATSAPP_INIT_URL = "https://webhooks.botpe.in/webhook/67d5992d746dcfd84f62e346";
    private final String WHATSAPP_NEGOTIATE_URL = "https://webhooks.botpe.in/webhook/67d71a80746dcfd84f6302f1";
    private final String WHATSAPP_ACCEPT_URL = "https://webhooks.botpe.in/webhook/67d71a80746dcfd84f6302f1";
    private final String WHATSAPP_DIRECT_ACCEPT_URL = "https://webhooks.botpe.in/webhook/684d7cc81d1fd0c920afb575";
    private final String WHATSAPP_REJECT_URL = "https://webhooks.botpe.in/webhook/681b21881f9f7b05384366a7";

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
        record WpRequestBody(
                String name,
                String number,
                String bhavId,
                String bhaav,
                String location,
                String date,
                String deliveryType,
                String mill
        ) {
        }
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavBook().getId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavBook().getId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String requirementId = generateRequirementId(event.getBhaavBook().getId(), event.getBhaavBook().getCreatedAt());
        String location = Objects.nonNull(event.getBhaavBookDTO()) ? event.getBhaavBookDTO().getMills().stream().map(MillDTO::getMillName).collect(Collectors.joining(",")) : "--";
//        Objects.nonNull(event.getBhaavBookDTO()) ? Objects.nonNull(event.getBhaavBookDTO().getStateName()) ? StringUtils.hasLength(event.getBhaavBookDTO().getStateName().getStateName()) ? event.getBhaavBookDTO().getStateName().getStateName(): "--" : "--" : "--"
        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                return;
            }
            BigDecimal price = event.getBhaavBook().getState().equals(broker.getAssociatedState()) ? event.getBhaavBook().getPrice() : event.getBhaavBook().getPriceBook().get(broker.getAssociatedState());
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    broker.getName(),
                    broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                    requirementId,
//                    BigDecimalFormat.format(event.getBhaavBook().getPrice()),
                    BigDecimalFormat.format(price),
                    "",
                    LocalDate.now().toString(),
                    SaudaTermEnums.Freight.EX_WAREHOUSE.name(),
                    StringUtils.hasLength(location) ? location : "--"
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_INIT_URL, requestEntity.getBody());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_INIT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Initial WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_INIT_URL, responseEntity.getBody());
        });
        partyRepo.findAllById(event.getPartyIds()).forEach(party -> {
            if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                return;
            }
            BigDecimal price = event.getBhaavBook().getState().equals(party.getAssociatedState()) ? event.getBhaavBook().getPrice() : event.getBhaavBook().getPriceBook().get(party.getAssociatedState());
            smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    party.getName(),
                    party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                    requirementId,
//                    BigDecimalFormat.format(event.getBhaavBook().getPrice()),
                    BigDecimalFormat.format(price),
                    "",
                    LocalDate.now().toString(),
                    SaudaTermEnums.Freight.EX_WAREHOUSE.name(),
                    StringUtils.hasLength(location) ? location : "--"
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_INIT_URL, requestEntity.getBody());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_INIT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Initial WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), WHATSAPP_INIT_URL, responseEntity.getBody());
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

        record WpRequestBody(
                String name,
                String number,
                String bhavId,
                String millQuoteTruck,
                String millQuotePrice,
                String reason,
                String count
        ) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String requirementId = generateRequirementId(event.getBhaavResponse().getBhaavBookId(), event.getBhaavResponse().getCreatedAt());
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        requirementId,
                        String.valueOf(event.getBhaavResponse().getOfficerNegotiatedTruck() == 0 ? event.getBhaavResponse().getBrokerRequestTruck() : event.getBhaavResponse().getOfficerNegotiatedTruck()),
                        BigDecimalFormat.format(
                                Objects.requireNonNullElse(event.getBhaavResponse().getOfficerNegotiatedPrice(),
                                        Objects.requireNonNullElse(event.getBhaavResponse().getBrokerRequestPrice(),
                                                Objects.requireNonNullElse(event.getBhaavResponse().getPriceBookBasePrice(), BigDecimal.ZERO)))),
                        "nego",
                        String.valueOf(event.getBhaavResponse().getNegotiationCount())
                ), headers);
                log.info("{}", WHATSAPP_NEGOTIATE_URL);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_NEGOTIATE_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_NEGOTIATE_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Negotiation WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_NEGOTIATE_URL, responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        party.getName(),
                        party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        requirementId,
                        String.valueOf(event.getBhaavResponse().getOfficerNegotiatedTruck() == 0 ? event.getBhaavResponse().getBrokerRequestTruck() : event.getBhaavResponse().getOfficerNegotiatedTruck()),
                        BigDecimalFormat.format(
                                Objects.requireNonNullElse(event.getBhaavResponse().getOfficerNegotiatedPrice(),
                                        Objects.requireNonNullElse(event.getBhaavResponse().getBrokerRequestPrice(),
                                                Objects.requireNonNullElse(event.getBhaavResponse().getPriceBookBasePrice(), BigDecimal.ZERO)))),
                        "nego",
                        String.valueOf(event.getBhaavResponse().getNegotiationCount())
                ), headers);
                log.info("{}", WHATSAPP_NEGOTIATE_URL);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_NEGOTIATE_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_NEGOTIATE_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Negotiation WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), WHATSAPP_NEGOTIATE_URL, responseEntity.getBody());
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
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                String params = String.format("?reason=reject&number=%s&name=%s",
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        broker.getName()
                );
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("Reject WhatsApp API Request [URL: {}]", WHATSAPP_REJECT_URL + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_REJECT_URL + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Reject WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_REJECT_URL, responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                    return;
                }
                String params = String.format("?reason=reject&number=%s&name=%s",
                        party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        party.getName()
                );
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("Reject WhatsApp API Request [URL: {}]", WHATSAPP_REJECT_URL + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_REJECT_URL + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Reject WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), WHATSAPP_REJECT_URL, responseEntity.getBody());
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

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavResponse().getBhaavBookId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavResponse().getBhaavBookId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());
        BhaavBook bhaavBook = bhaavBookRepo.findById(event.getBhaavResponse().getBhaavBookId()).orElse(BhaavBook.builder().millIds(List.of()).build());
        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(event.getBhaavResponse().getId()).orElse(SaudaBook.builder().saudaId("--").build());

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

        if (Objects.nonNull(mill) && Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp approve message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                String params = String.format("?name=%s&number=%s&reason=%s&expectedDelivery=%s&millAddress=%s&mill=%s&saudaId=%s&finalTruckQuantity=%d&finalQuotePrice=%s",
                        broker.getName(), broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        "accepted", Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)),
                        millAddress, millName, saudaBook.getSaudaId(), event.getTruckNumber(), event.getPrice() + "/quintal"
                );
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("Approve WhatsApp API Request [URL: {}]", WHATSAPP_ACCEPT_URL + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_ACCEPT_URL + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Approve WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_ACCEPT_URL + params, responseEntity.getBody());

                if (!smsRecord.getBrokerIds().contains(event.getSendTo().brokerId())) {
                    smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), event.getSendTo().brokerId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp approve message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                    return;
                }
                String params = String.format("?name=%s&number=%s&reason=%s&expectedDelivery=%s&millAddress=%s&mill=%s&saudaId=%s&finalTruckQuantity=%d&finalQuotePrice=%s",
                        party.getName(), party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        "accepted", Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)),
                        millAddress, millName, saudaBook.getSaudaId(), event.getTruckNumber(), event.getPrice() + "/quintal"
                );
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                log.info("Approve WhatsApp API Request [URL: {}]", WHATSAPP_ACCEPT_URL + params);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_ACCEPT_URL + params, HttpMethod.GET, requestEntity, JsonNode.class);
                log.info("Approve WhatsApp API Called party Name: {}, Url: {},  Response: {}", party.getName(), WHATSAPP_ACCEPT_URL + params, responseEntity.getBody());

                if (!smsRecord.getPartiesIds().contains(event.getSendTo().partyId())) {
                    smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), event.getSendTo().partyId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        log.info("Handled WhatsAppApproveMessageEvent");
    }

    /**
     * handleWhatsDirectAppApproveMessageEvent - Handles WhatsApp Approve Message Event.
     * Sends approval messages to brokers and parties using the WhatsApp API.
     * <p>
     * Logic:
     * - Retrieves or creates an SMS record for the given BhaavBook.
     * - Identifies the mill details and constructs approval message parameters.
     * - Sends messages to brokers and parties with approval details like name,
     * number, sauda ID, truck quantity, and price.
     * - Updates the SMS record with broker and party IDs.
     *
     * @param event the WhatsAppDirectApproveMessageEvent containing approval details
     */
    @Async
    @EventListener
    public void handleWhatsDirectAppApproveMessageEvent(WhatsAppDirectApproveMessageEvent event) {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        record WpRequestBody(
                String name,
                String number,
                String expectedDelivery,
                String mill,
                String saudaId,
                int finalTruckQuantity,
                String finalQuotePrice
        ) {
        }

        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavResponse().getBhaavBookId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavResponse().getBhaavBookId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());

        Mill mill = millRepo.findById(event.getMillId()).orElse(null);
        String millName;
        String millAddress;
        if (Objects.nonNull(super.mapFromMillEntity(mill))) {
            millName = mill.getMillName();
            millAddress = mill.getMillAddress();
        } else {
            millName = "--";
            millAddress = "--";
        }

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp direct-approve message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)).toString(),
                        millName,
                        event.getSaudaId(),
                        event.getTruckNumber(),
                        event.getPrice() + "/quintal"
                ), headers);

                log.info("Direct WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_DIRECT_ACCEPT_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_DIRECT_ACCEPT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Direct WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_DIRECT_ACCEPT_URL, responseEntity.getBody());

                if (!smsRecord.getBrokerIds().contains(event.getSendTo().brokerId())) {
                    smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), event.getSendTo().brokerId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp direct-approve message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        party.getName(),
                        party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)).toString(),
                        millName,
                        event.getSaudaId(),
                        event.getTruckNumber(),
                        event.getPrice() + "/quintal"
                ), headers);

                log.info("Direct WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_DIRECT_ACCEPT_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_DIRECT_ACCEPT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Direct WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), WHATSAPP_DIRECT_ACCEPT_URL, responseEntity.getBody());

                if (!smsRecord.getPartiesIds().contains(event.getSendTo().partyId())) {
                    smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), event.getSendTo().partyId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        log.info("Handled WhatsAppDirectApproveMessageEvent");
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
    /**
     * isDemoWhatsappNumber - Checks if the given WhatsApp number is a demo/generated number.
     * Demo numbers are 14 digits (generated from timestamp) and should not receive WhatsApp messages.
     *
     * @param number the WhatsApp number to check
     * @return true if the number is a demo number (length > 12), false otherwise
     */
    private boolean isDemoWhatsappNumber(String number) {
        return number != null && number.length() > 12;
    }

    private List<Long> updateList(List<Long> brokerIds, Long brokerId) {
        HashSet<Long> brokerIdSet = new HashSet<>(brokerIds); // Ensure uniqueness
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }
}
