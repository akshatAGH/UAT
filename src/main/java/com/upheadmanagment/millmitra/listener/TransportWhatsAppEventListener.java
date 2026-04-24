/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.TransporterIds;
import com.upheadmanagment.millmitra.dto.request_response.sauda.transport.TransportRequestDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.notification.TransportSMSRecord;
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
import java.util.stream.Collectors;

/**
 * TransportWhatsAppEventListener - Listens for WhatsApp events related to transport requests.
 * This class handles various events such as sending notifications, negotiation messages, and rejection messages to transporters.
 */
@Slf4j
@Component
public class TransportWhatsAppEventListener extends BaseService {
    private final String BOTPE_API_URL = "https://webhooks.botpe.in/webhook/682c7dc89c7a4c559db7a966";
    // Legacy URL constants kept for reference only – all traffic now flows through BOTPE_API_URL
    private final String WHATSAPP_INIT_URL = BOTPE_API_URL;
    private final String WHATSAPP_NEGOTIATE_URL = BOTPE_API_URL;
    private final String WHATSAPP_ACCEPT_URL = BOTPE_API_URL;
    private final String WHATSAPP_REJECT_URL = BOTPE_API_URL;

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
        String products = productBagMappingRepo.findAllByIdsAndDeletedFalse(event.getTransportRequest().getProductIds()).stream().map(
                super::mapFromProductBagMapping
        ).collect(Collectors.collectingAndThen(
                Collectors.toList(),
                list -> list.stream().map(ProductBagMappingDTO::getProductSKU).collect(Collectors.joining(", "))
        ));

        TransportRequestDTO transportRequestDTO = super.mapFromTransportRequestEntity(event.getTransportRequest());
        transporterRepo.findAllById(transporterIdList).forEach(transporter -> {
            smsRecord.setTransportIds(updateList(smsRecord.getTransportIds(), transporter.getId()));
            // All original fields preserved + new BotPe integration fields
            record WpRequestBody(
                    String id,
                    String event_type,
                    String source,
                    String product,
                    String requirementId,
                    String name,
                    String phone,
                    String totalWeight,
                    String region,
                    String mill
            ) {
            }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String reqId = generateRequirementId(event.getTransportRequest().getId(), event.getTransportRequest().getCreatedAt());
            String formattedPhone = transporter.getWhatsappNumber().length() > 10 && transporter.getWhatsappNumber().contains("91") ? transporter.getWhatsappNumber() : "91" + transporter.getWhatsappNumber();
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    reqId,
                    "transport",
                    "millmitra",
                    products,
                    reqId,
                    transporter.getName(),
                    formattedPhone,
                    BigDecimalFormat.format(event.getTransportRequest().getTotalQuantity()) + " metric tons",
                    transportRequestDTO.getRegion().getRegionName(),
                    transportRequestDTO.getMill().getMillName()
            ), headers);

            log.info(requestEntity.toString());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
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
                record WpRequestBody(
                        String id,
                        String event_type,
                        String source,
                        String name,
                        String phone,
                        String requirementId,
                        String quotedTruck,
                        String quotedRequestedPrice,
                        int count
                ) {
                }
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                String reqId = generateRequirementId(event.getTransporterSauda().getTransportRequestId(), event.getTransporterSauda().getCreatedAt());
                String formattedPhone = transporter.getWhatsappNumber().length() > 10 && transporter.getWhatsappNumber().contains("91") ? transporter.getWhatsappNumber() : "91" + transporter.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        reqId,
                        "negotiation",
                        "millmitra",
                        transporter.getName(),
                        formattedPhone,
                        reqId,
                        String.valueOf(event.getTransporterSauda().getTruckCount()),
                        BigDecimalFormat.format(event.getTransporterSauda().getOfficerRequestFreightRate()),
                        event.getTransporterSauda().getNegotiationCount()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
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
