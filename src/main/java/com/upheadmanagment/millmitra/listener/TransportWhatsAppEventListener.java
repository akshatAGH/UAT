/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.botpe.BotPeRequireField;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.TransporterIds;
import com.upheadmanagment.millmitra.dto.request_response.sauda.transport.TransportRequestDTO;
import com.upheadmanagment.millmitra.entity.notification.TransportSMSRecord;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransporterSauda;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.sauda.transport.TransportSMSRecordRepo;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.ListUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * TransportWhatsAppEventListener - Listens for WhatsApp events related to transport requests.
 * This class handles various events such as sending notifications, negotiation messages, and rejection messages to transporters.
 */
@Slf4j
@Component
public class TransportWhatsAppEventListener extends BaseService {
    private final String BOTPE_API_URL = "https://mimt.botpe.in";
    private final String INTAKE_FORM_API_URL = BOTPE_API_URL + "/functions/v1/intake-form";
    private final String INTAKE_FORM_BEARER_TOKEN = "A7fK9xQ2LmP8zR4vT6YcW";
    // Legacy URL constants kept for reference only – all traffic now flows through BOTPE_API_URL
    private final String WHATSAPP_INIT_URL = BOTPE_API_URL;
    private final String WHATSAPP_NEGOTIATE_URL = BOTPE_API_URL;
    private final String WHATSAPP_ACCEPT_URL = BOTPE_API_URL;
    private final String WHATSAPP_REJECT_URL = BOTPE_API_URL;

    private static final List<BotPeRequireField> TRANSPORT_REQUIRE_FIELD = List.of(
            new BotPeRequireField("trucks", 1, null, "no"),
            new BotPeRequireField("price", 1, null, "rs")
    );

    @Qualifier("whatsAppTemplate")
    @Autowired
    private RestTemplate whatsAppTemplate;
    @Autowired
    private TransportSMSRecordRepo transportSMSRecordRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;

    /**
     * handleTransportWhatsAppNetworkMessageEvent - Handles Transport WhatsApp Network Message Event.
     * Processes the event to send notifications to transporters and updates the transport SMS record.
     *
     * @param event the TransportWhatsAppNetworkMessageEvent containing transporter IDs and transport request details
     */
    @Async
    @EventListener
    public void handleTransportWhatsAppNetworkMessageEvent(TransportWhatsAppNetworkMessageEvent event) {
        ArrayList<Long> transporterIdList = new ArrayList<>(event.getTransporterIds().transporterIds());
        if (event.getTransporterIds().segmentIds() != null && !event.getTransporterIds().segmentIds().isEmpty()) {
            convertSegmentToEntity(transporterIdList, event.getTransporterIds());
        }
        TransportSMSRecord smsRecord = transportSMSRecordRepo.findByTransportRequestId(event.getTransportRequest().getId())
                .orElse(TransportSMSRecord.builder().transportRequestId(event.getTransportRequest().getId())
                        .transportIds(new ArrayList<>()).build());
        transporterRepo.findAllById(transporterIdList).forEach(transporter -> {
            if (isDemoWhatsappNumber(transporter.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to transporter '{}' – demo number detected: {}", transporter.getName(), transporter.getWhatsappNumber());
                return;
            }
            smsRecord.setTransportIds(updateList(smsRecord.getTransportIds(), transporter.getId()));
            Integer truckCount = transportSaudaRepo
                    .findByTransportRequestIdAndTransporterIdAndDeletedFalse(event.getTransportRequest().getId(), transporter.getId())
                    .map(TransporterSauda::getTruckCount)
                    .orElse(null);
            BigDecimal freightPrice = transportSaudaRepo
                    .findByTransportRequestIdAndTransporterIdAndDeletedFalse(event.getTransportRequest().getId(), transporter.getId())
                    .map(sauda -> Objects.requireNonNullElse(sauda.getTransporterRequestFreightRate(), sauda.getOfficerRequestFreightRate()))
                    .orElse(null);
            // BotPe transport intake format
            record WpRequestBody(
                    String mobileNumber,
                    String event_type,
                    String source,
                    String requirementId,
                    Integer count,
                    BigDecimal price,
                    List<BotPeRequireField> requireField
            ) {
            }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + INTAKE_FORM_BEARER_TOKEN);
            String reqId = generateRequirementId(event.getTransportRequest().getId(), event.getTransportRequest().getCreatedAt());
            String formattedPhone = transporter.getWhatsappNumber().length() > 10 && transporter.getWhatsappNumber().contains("91") ? transporter.getWhatsappNumber() : "91" + transporter.getWhatsappNumber();
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    formattedPhone,
                    "new",
                    "transport",
                    reqId,
                    truckCount,
                    freightPrice,
                    TRANSPORT_REQUIRE_FIELD
            ), headers);

            log.info(requestEntity.toString());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Sending initial massage to transporter. Name : {}, Number : {}, Response : {}",
                    transporter.getName(), transporter.getWhatsappNumber(), responseEntity.getBody());
        });

        transportSMSRecordRepo.save(smsRecord);
        log.info("Handled TransportWhatsAppNetworkMessageEvent");
    }

    /**
     * handleTransportWhatsAppNegotiationMessageEvent - Handles Transport WhatsApp Negotiation Message Event.
     * Sends negotiation messages to transporters and updates the transport SMS record.
     *
     * @param event the TransportWhatsAppNegotiationMessageEvent containing negotiation details
     */
    @Async
    @EventListener
    public void handleTransportWhatsAppNegotiationMessageEvent(TransportWhatsAppNegotiationMessageEvent event) {

        TransportSMSRecord salesSMSRecord = transportSMSRecordRepo.findByTransportRequestId(event.getTransporterSauda().getTransportRequestId())
                .orElse(TransportSMSRecord.builder().transportRequestId(event.getTransporterSauda().getTransportRequestId())
                        .transportIds(new ArrayList<>()).build());

        if (event.getSendTo() != null) {
            transporterRepo.findById(event.getSendTo()).ifPresent(transporter -> {
                salesSMSRecord.setTransportIds(updateList(salesSMSRecord.getTransportIds(), transporter.getId()));
                // All original fields preserved + new BotPe integration fields
                record NegoHistoryEntry(int round, String by, BigDecimal price) {}
                record WpRequestBody(
                        String mobileNumber,
                        String event_type,
                        String source,
                        String requirementId,
                        Integer count,
                        BigDecimal price,
                        int round,
                        int maxRounds,
                        List<NegoHistoryEntry> history,
                        List<BotPeRequireField> requireField
                ) {
                }
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("Authorization", "Bearer " + INTAKE_FORM_BEARER_TOKEN);
                String reqId = generateRequirementId(event.getTransporterSauda().getTransportRequestId(), event.getTransporterSauda().getCreatedAt());
                String formattedPhone = transporter.getWhatsappNumber().length() > 10 && transporter.getWhatsappNumber().contains("91") ? transporter.getWhatsappNumber() : "91" + transporter.getWhatsappNumber();
                int round = event.getTransporterSauda().getNegotiationCount();
                List<NegoHistoryEntry> history = new ArrayList<>();
                if (event.getTransporterSauda().getTransporterRequestFreightRate() != null) {
                    history.add(new NegoHistoryEntry(Math.max(1, round - 1), "seller", event.getTransporterSauda().getTransporterRequestFreightRate()));
                }
                if (event.getTransporterSauda().getOfficerRequestFreightRate() != null) {
                    history.add(new NegoHistoryEntry(Math.max(1, round - 1), "buyer", event.getTransporterSauda().getOfficerRequestFreightRate()));
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        formattedPhone,
                        "nego",
                        "transport",
                        reqId,
                        event.getTransporterSauda().getTruckCount(),
                        Objects.requireNonNullElse(event.getTransporterSauda().getOfficerRequestFreightRate(), BigDecimal.ZERO),
                        round,
                        3,
                        history,
                        TRANSPORT_REQUIRE_FIELD
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Sending negotiation massage to transporter Name : {}, Negotiate Amount : {}, Response : {}",
                        transporter.getName(), event.getTransporterSauda().getOfficerRequestFreightRate(), responseEntity.getBody());
            });
        }
        transportSMSRecordRepo.save(salesSMSRecord);
        log.info("Handled TransportWhatsAppNegotiationMessageEvent");
    }

    /**
     * handleTransportWhatsAppRejectMessageEvent - Handles Transport WhatsApp Reject Message Event.
     * Sends rejection messages to transporters and updates the transport SMS record.
     *
     * @param event the TransportWhatsAppRejectMessageEvent containing rejection details
     */
    @Async
    @EventListener
    public void handleTransportWhatsAppRejectMessageEvent(TransportWhatsAppRejectMessageEvent event) {

        TransportSMSRecord transportSMSRecord = transportSMSRecordRepo.findByTransportRequestId(event.getTransporterSauda().getTransportRequestId())
                .orElse(TransportSMSRecord.builder().transportRequestId(event.getTransporterSauda().getTransportRequestId())
                        .transportIds(new ArrayList<>()).build());

        // All original fields preserved + new BotPe integration fields
        record WpRejectBody(
                String id,
                String event_type,
                String source,
                String name,
                String phone,
                String type
        ) {
        }

        if (event.getSendTo() != null) {
            transporterRepo.findById(event.getSendTo()).ifPresent(transporter -> {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                String formattedPhone = transporter.getWhatsappNumber().length() > 10 && transporter.getWhatsappNumber().contains("91") ? transporter.getWhatsappNumber() : "91" + transporter.getWhatsappNumber();
                HttpEntity<WpRejectBody> requestEntity = new HttpEntity<>(new WpRejectBody(
                        generateRequirementId(event.getTransporterSauda().getTransportRequestId(), event.getTransporterSauda().getCreatedAt()),
                        "transport_reject",
                        "millmitra",
                        transporter.getName(),
                        formattedPhone,
                        "reject"
                ), headers);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Sending Reject massage to transporter Name : {}, Response : {}",
                        transporter.getName(), responseEntity.getBody());
            });
        }
        transportSMSRecordRepo.save(transportSMSRecord);
        log.info("Handled TransportWhatsAppRejectMessageEvent");
    }

    /**
     * handleWhatsAppApproveMessageEvent - Handles WhatsApp Approve Message Event.
     * Sends approval messages to transporters and updates the transport SMS record.
     *
     * @param event the TransportWhatsAppApproveMessageEvent containing approval details
     */
    @Async
    @EventListener
    public void handleWhatsAppApproveMessageEvent(TransportWhatsAppApproveMessageEvent event) {

        TransportSMSRecord transportSMSRecord = transportSMSRecordRepo.findByTransportRequestId(event.getTransporterSauda().getTransportRequestId())
                .orElse(TransportSMSRecord.builder().transportRequestId(event.getTransporterSauda().getTransportRequestId())
                        .transportIds(new ArrayList<>()).build());

        // All original fields preserved + new BotPe integration fields
        record WpApproveBody(
                String id,
                String event_type,
                String source,
                String name,
                String phone,
                String type,
                String mill,
                int truck,
                String freight,
                String paymentType
        ) {
        }

        TransportRequestDTO transportRequestDTO = super.mapFromTransportRequestEntity(transportRequestRepo.findById(event.getTransporterSauda().getTransportRequestId()).orElse(null));
        if (event.getSendTo() != null) {
            transporterRepo.findById(event.getSendTo()).ifPresent(transporter -> {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                String formattedPhone = transporter.getWhatsappNumber().length() > 10 && transporter.getWhatsappNumber().contains("91") ? transporter.getWhatsappNumber() : "91" + transporter.getWhatsappNumber();
                HttpEntity<WpApproveBody> requestEntity = new HttpEntity<>(new WpApproveBody(
                        generateRequirementId(event.getTransporterSauda().getTransportRequestId(), event.getTransporterSauda().getCreatedAt()),
                        "transport_accept",
                        "millmitra",
                        transporter.getName(),
                        formattedPhone,
                        "commit",
                        Objects.nonNull(transportRequestDTO) ? transportRequestDTO.getMill().getMillName() : "--",
                        event.getTransporterSauda().getTruckCount(),
                        BigDecimalFormat.format(Objects.requireNonNullElse(event.getTransporterSauda().getOfficerRequestFreightRate(), Objects.requireNonNullElse(event.getTransporterSauda().getTransporterRequestFreightRate(), BigDecimal.ZERO))),
                        event.getTransporterSauda().getSaudaTermAdvancePayment() ? "Advance ₹" + BigDecimalFormat.format(event.getTransporterSauda().getSaudaTermAdvancePaymentAmount()) : "No Advance"
                ), headers);
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Sending Approve massage to transporter Name : {}, Response : {}",
                        transporter.getName(), responseEntity.getBody());
                if (!transportSMSRecord.getTransportIds().contains(event.getSendTo())) {
                    transportSMSRecord.setTransportIds(updateList(transportSMSRecord.getTransportIds(), event.getSendTo()));
                    transportSMSRecordRepo.save(transportSMSRecord);
                }
            });
        }
        transportSMSRecordRepo.save(transportSMSRecord);
        log.info("Handled WhatsAppApproveMessageEvent");
    }

    /**
     * updateList - Updates the list of IDs by adding a new ID.
     * Ensures that the list remains unique.
     *
     * @param previousIds the existing list of IDs
     * @param newId       the new ID to be added
     * @return a list containing unique IDs
     */
    private List<Long> updateList(List<Long> previousIds, Long newId) {
        HashSet<Long> idSet = new HashSet<>(previousIds);
        idSet.add(newId);
        previousIds.clear();
        previousIds.addAll(idSet);
        return previousIds;
    }

    /**
     * Checks if the given WhatsApp number is a demo/generated number.
     */
    private boolean isDemoWhatsappNumber(String number) {
        return number != null && number.length() > 12;
    }

//    private String generateRequirementId(Long id, LocalDateTime createDateTime) {
//        String idString = String.valueOf(id);
//        String dateString = createDateTime.format(DateTimeFormatter.ofPattern("yyMMdd"));
//        return "REQ" + dateString + idString;
//    }

    /**
     * convertSegmentToEntity - Converts segment IDs to transporter IDs.
     * Updates the transporter ID list based on the segment IDs.
     *
     * @param ids            the list of transporter IDs to be updated
     * @param transporterIds the TransporterIds object containing segment IDs
     */
    private void convertSegmentToEntity(ArrayList<Long> ids, TransporterIds transporterIds) {
        segmentationRepo.findAllById(transporterIds.segmentIds()).forEach(segmentation -> {
            if (segmentation.isTransporterId()) {
                ListUtils.updateList(ids, segmentation.getIds());
            }
        });
    }

}
