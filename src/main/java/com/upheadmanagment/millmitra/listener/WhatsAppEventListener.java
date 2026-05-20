/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.botpe.BotPeRequireField;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.notification.SMSRecord;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.event.purchase.*;
import com.upheadmanagment.millmitra.repository.auth.UserMillRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.BhaavBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SMSRecordRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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
//    private final String BOTPE_API_URL = "https://mimt.botpe.in";
    private final String BOTPE_API_URL = "https://sqyxladlprpyyadtmppm.supabase.co";
    // Supabase intake-form endpoint (Purchase Init & Nego)
    private final String INTAKE_FORM_API_URL = BOTPE_API_URL + "/functions/v1/intake-form";
    private final String INTAKE_FORM_BEARER_TOKEN = "A7fK9xQ2LmP8zR4vT6YcW";
    // Legacy URL constants kept for reference only – all traffic now flows through BOTPE_API_URL
    private final String WHATSAPP_INIT_URL = BOTPE_API_URL;
    private final String WHATSAPP_NEGOTIATE_URL = BOTPE_API_URL;
    private final String WHATSAPP_ACCEPT_URL = BOTPE_API_URL;
    private final String WHATSAPP_DIRECT_ACCEPT_URL = BOTPE_API_URL;
    private final String WHATSAPP_REJECT_URL = BOTPE_API_URL;

    // ── Static requireField arrays sent with every Purchase Init / Nego call ──
    private static final List<BotPeRequireField> PURCHASE_REQUIRE_FIELD = List.of(
            new BotPeRequireField("trucks",   1,    null, "no"),
            new BotPeRequireField("quantity", 1,    null, "mt"),
            new BotPeRequireField("price",    null, null, "rs")
    );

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
        /*
         * Outgoing payload – BotPe Purchase Init format (Supabase intake-form).
         *
         * NOTE: {@code productId} and {@code products} are currently passed as {@code null}
         * because the {@link BhaavBook} entity does not track a product/commodity reference.
         * The BotPe Dynamic Forms spec expects these fields (e.g. productId=12, products=[{id:12, name:"Wheat"}]).
         * Once a product column is added to BhaavBook, populate these from the entity.
         */
        record BotPeProduct(Long id, String name, BigDecimal rate) {}
        record WpRequestBody(
                String mobileNumber,
                String event_type,
                String source,
                String requirementId,
                Long productId,
                List<BotPeProduct> products,
                BigDecimal price,
                int count,
                String state,
                List<BotPeRequireField> requireField
        ) {
        }
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(event.getBhaavBook().getId())
                .orElse(SMSRecord.builder().bhaavId(event.getBhaavBook().getId())
                        .brokerIds(List.of())
                        .partiesIds(List.of()).build());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + INTAKE_FORM_BEARER_TOKEN);
        String requirementId = generateRequirementId(event.getBhaavBook().getId(), event.getBhaavBook().getCreatedAt());
        String location = Objects.nonNull(event.getBhaavBookDTO()) ? event.getBhaavBookDTO().getMills().stream().map(MillDTO::getMillName).collect(Collectors.joining(",")) : "--";
        int truckCount = event.getBhaavBook().getTrucks();
        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                return;
            }
            Long brokerState = Objects.requireNonNullElse(broker.getAssociatedState(), event.getBhaavBook().getState());
            BigDecimal price = event.getBhaavBook().getState().equals(brokerState)
                    ? event.getBhaavBook().getPrice()
                    : event.getBhaavBook().getPriceBook().getOrDefault(brokerState, event.getBhaavBook().getPrice());
            smsRecord.setBrokerIds(updateList(smsRecord.getBrokerIds(), broker.getId()));
            String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
            String stateName = stateRepo.findById(brokerState).orElseGet(() -> State.builder().build()).getStateName();
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    formattedPhone,
                    "new",
                    "purchase",
                    requirementId,
                    null,
                    null,
                    price,
                    truckCount,
                    stateName,
                    PURCHASE_REQUIRE_FIELD
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
            ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, String.class);
            log.info("Initial WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
        });
        partyRepo.findAllById(event.getPartyIds()).forEach(party -> {
            if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                return;
            }
            Long partyState = Objects.requireNonNullElse(party.getAssociatedState(), event.getBhaavBook().getState());
            BigDecimal price = event.getBhaavBook().getState().equals(partyState)
                    ? event.getBhaavBook().getPrice()
                    : event.getBhaavBook().getPriceBook().getOrDefault(partyState, event.getBhaavBook().getPrice());
            smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), party.getId()));
            String formattedPhone = party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber();
            String stateName = stateRepo.findById(partyState).orElseGet(() -> State.builder().build()).getStateName();
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    formattedPhone,
                    "new",
                    "purchase",
                    requirementId,
                    null,
                    null,
                    price,
                    truckCount,
                    stateName,
                    PURCHASE_REQUIRE_FIELD
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
            ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, String.class);
            log.info("Initial WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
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

        // Nego history entry – represents one round of price exchange
        record NegoHistoryEntry(int round, String by, BigDecimal price, String at) {
        }

        /*
         * BotPe Purchase Nego payload (Supabase intake-form).
         *
         * NOTE: {@code productId} is currently passed as {@code null} because {@link BhaavBook}
         * has no product/commodity field. The Dynamic Forms spec expects it
         * (e.g. productId=12). Populate once product tracking is added to the purchase flow.
         *
         * Fields intentionally omitted vs purchase:new — count, state, requireField —
         * are not part of the purchase:nego spec.
         */
        record WpRequestBody(
                String mobileNumber,
                String event_type,
                String source,
                String requirementId,
                Long productId,
                BigDecimal price,
                int round,
                int maxRounds,
                List<NegoHistoryEntry> history
        ) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + INTAKE_FORM_BEARER_TOKEN);

        String requirementId = generateRequirementId(event.getBhaavResponse().getBhaavBookId(), event.getBhaavResponse().getCreatedAt());
        BigDecimal effectivePrice = Objects.requireNonNullElse(event.getBhaavResponse().getOfficerNegotiatedPrice(),
                Objects.requireNonNullElse(event.getBhaavResponse().getBrokerRequestPrice(),
                        Objects.requireNonNullElse(event.getBhaavResponse().getPriceBookBasePrice(), BigDecimal.ZERO)));
        int negoCount = event.getBhaavResponse().getNegotiationCount();
        int prevRound = Math.max(1, negoCount - 1);
        // Build history from available price data
        List<NegoHistoryEntry> history = new ArrayList<>();
        if (Objects.nonNull(event.getBhaavResponse().getBrokerRequestPrice())) {
            String buyerAt = Objects.nonNull(event.getBhaavResponse().getResponseTimeStamps())
                    ? event.getBhaavResponse().getResponseTimeStamps().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "Z"
                    : null;
            history.add(new NegoHistoryEntry(prevRound, "buyer", event.getBhaavResponse().getBrokerRequestPrice(), buyerAt));
        }
        if (Objects.nonNull(event.getBhaavResponse().getOfficerNegotiatedPrice())) {
            String sellerAt = Objects.nonNull(event.getBhaavResponse().getUpdatedAt())
                    ? event.getBhaavResponse().getUpdatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "Z"
                    : null;
            history.add(new NegoHistoryEntry(prevRound, "seller", event.getBhaavResponse().getOfficerNegotiatedPrice(), sellerAt));
        }

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        formattedPhone,
                        "nego",
                        "purchase",
                        requirementId,
                        null,
                        effectivePrice,
                        negoCount,
                        3,
                        history
                ), headers);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Negotiation WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                    return;
                }
                String formattedPhone = party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        formattedPhone,
                        "nego",
                        "purchase",
                        requirementId,
                        null,
                        effectivePrice,
                        negoCount,
                        3,
                        history
                ), headers);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Negotiation WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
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
        // All original fields preserved (reason, name, phone) + new BotPe integration fields
        record WpRejectBody(
                String id,
                String event_type,
                String source,
                String reason,
                String name,
                String phone
        ) {
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
                HttpEntity<WpRejectBody> requestEntity = new HttpEntity<>(new WpRejectBody(
                        "purchase_reject_" + broker.getId(),
                        "purchase_reject",
                        "millmitra",
                        "reject",
                        broker.getName(),
                        formattedPhone
                ), headers);
                log.info("Reject WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Reject WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), BOTPE_API_URL, responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().partyId()))
            partyRepo.findById(event.getSendTo().partyId()).ifPresent(party -> {
                if (isDemoWhatsappNumber(party.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to party '{}' – demo number detected: {}", party.getName(), party.getWhatsappNumber());
                    return;
                }
                String formattedPhone = party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber();
                HttpEntity<WpRejectBody> requestEntity = new HttpEntity<>(new WpRejectBody(
                        "purchase_reject_" + party.getId(),
                        "purchase_reject",
                        "millmitra",
                        "reject",
                        party.getName(),
                        formattedPhone
                ), headers);
                log.info("Reject WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Reject WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), BOTPE_API_URL, responseEntity.getBody());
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
                String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
                // All original fields preserved + new BotPe integration fields
                record WpApproveBody(String id, String event_type, String source, String name, String phone,
                                     String reason, String expectedDelivery, String millAddress, String mill,
                                     String saudaId, int finalTruckQuantity, String finalQuotePrice) {
                }
                HttpEntity<WpApproveBody> requestEntity = new HttpEntity<>(new WpApproveBody(
                        saudaBook.getSaudaId(),
                        "purchase_accept",
                        "millmitra",
                        broker.getName(),
                        formattedPhone,
                        "accepted",
                        String.valueOf(Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7))),
                        millAddress, millName, saudaBook.getSaudaId(), event.getTruckNumber(), event.getPrice() + "/quintal"
                ), headers);
                log.info("Approve WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Approve WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), BOTPE_API_URL, responseEntity.getBody());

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
                String formattedPhone = party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber();
                record WpApproveBody(String id, String event_type, String source, String name, String phone,
                                     String reason, String expectedDelivery, String millAddress, String mill,
                                     String saudaId, int finalTruckQuantity, String finalQuotePrice) {
                }
                HttpEntity<WpApproveBody> requestEntity = new HttpEntity<>(new WpApproveBody(
                        saudaBook.getSaudaId(),
                        "purchase_accept",
                        "millmitra",
                        party.getName(),
                        formattedPhone,
                        "accepted",
                        String.valueOf(Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7))),
                        millAddress, millName, saudaBook.getSaudaId(), event.getTruckNumber(), event.getPrice() + "/quintal"
                ), headers);
                log.info("Approve WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Approve WhatsApp API Called party Name: {}, Url: {},  Response: {}", party.getName(), BOTPE_API_URL, responseEntity.getBody());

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

        // All original fields preserved + new BotPe integration fields
        record WpRequestBody(
                String id,
                String event_type,
                String source,
                String name,
                String phone,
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
                        event.getSaudaId(),
                        "purchase_accept",
                        "millmitra",
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)).toString(),
                        millName,
                        event.getSaudaId(),
                        event.getTruckNumber(),
                        event.getPrice() + "/quintal"
                ), headers);

                log.info("Direct WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Direct WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), BOTPE_API_URL, responseEntity.getBody());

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
                        event.getSaudaId(),
                        "purchase_accept",
                        "millmitra",
                        party.getName(),
                        party.getWhatsappNumber().length() > 10 && party.getWhatsappNumber().contains("91") ? party.getWhatsappNumber() : "91" + party.getWhatsappNumber(),
                        Objects.requireNonNullElse(event.getDeliveryDate(), LocalDate.now().plusDays(7)).toString(),
                        millName,
                        event.getSaudaId(),
                        event.getTruckNumber(),
                        event.getPrice() + "/quintal"
                ), headers);

                log.info("Direct WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<String> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, String.class);
                log.info("Direct WhatsApp API Called Party Name: {}, Url: {},  Response: {}", party.getName(), BOTPE_API_URL, responseEntity.getBody());

                if (!smsRecord.getPartiesIds().contains(event.getSendTo().partyId())) {
                    smsRecord.setPartiesIds(updateList(smsRecord.getPartiesIds(), event.getSendTo().partyId()));
                    smsRecordRepo.save(smsRecord);
                }
            });
        log.info("Handled WhatsAppDirectApproveMessageEvent");
    }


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
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }
}
