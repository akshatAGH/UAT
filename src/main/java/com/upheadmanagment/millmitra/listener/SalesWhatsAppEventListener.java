/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.SalesSMSRecord;
import com.upheadmanagment.millmitra.event.SalesWhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.SalesWhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.SalesWhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.SalesWhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.SalesSMSRecordRepo;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * Listener for handling various WhatsApp-related sales events.
 * This class listens to events and sends appropriate WhatsApp messages
 * to brokers and customers based on the event type.
 */
@Slf4j
@Component
public class SalesWhatsAppEventListener extends BaseService {
    private final String initialTemplateCallUrl = "https://webhooks.botpe.in/webhook/682c7dc89c7a4c559db7a966";
    private final String negotiateTemplateCallUrl = "https://webhooks.botpe.in/bot/inbound/684039581d1fd0c920ab661e";
    //    private final String rejectTemplateCallUrl = "https://webhooks.botpe.in/webhook/683580711eff33b6f1b72124";
    private final String rejectTemplateCallUrl = "https://webhooks.botpe.in/webhook/684043221d1fd0c920ab6bef";
    private final String approveTemplateCallUrl = "https://webhooks.botpe.in/webhook/684043221d1fd0c920ab6bef";

    @Qualifier("whatsAppTemplate")
    @Autowired
    private RestTemplate whatsAppTemplate;
    @Autowired
    private SalesSMSRecordRepo salesSMSRecordRepo;

    /**
     * Handles the SalesWhatsAppNetworkMessageEvent.
     * Sends notifications to brokers and customers about a network message.
     *
     * @param event the SalesWhatsAppNetworkMessageEvent containing event details
     */
    @Async
    @EventListener
    public void handleSalesWhatsAppNetworkMessageEvent(SalesWhatsAppNetworkMessageEvent event) {
        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(event.getProductBhaavBook().getId())
                .orElse(SalesSMSRecord.builder().productBhaavBookId(event.getProductBhaavBook().getId())
                        .brokerIds(new ArrayList<>())
                        .customerIds(new ArrayList<>()).build());

        String requirementId = generateRequirementId(event.getProductBhaavBook().getId(), event.getProductBhaavBook().getCreatedAt());


        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
            log.info("Sending Individual notification to broker: {}, Name : {}", broker.getId(), broker.getName());
            record WpRequestBody(
                    String date,
                    String requirementId,
                    String name,
                    String number,
                    String mill
            ) {
            }

            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    LocalDate.now().toString(),
                    requirementId,
                    broker.getName(),
                    broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                    (long) event.getProductBhaavBookDTO().getMill().size() == 0 ? "--" : event.getProductBhaavBookDTO().getMill().get(0).getMillName()
            ), headers);

            log.info(requestEntity.toString());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(initialTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
            log.error("Response from Whatsapp when initial template called : {}", responseEntity.getBody());
        });
        customerRepo.findAllById(event.getCustomerIds()).forEach(customer -> {
            salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
            log.info("Sending notification to customer: {}, Name : {}", customer.getId(), customer.getName());
        });
        salesSMSRecordRepo.save(salesSMSRecord);
        log.info("Handled SalesWhatsAppNetworkMessageEvent");
    }

    /**
     * Handles the SalesWhatsAppNegotiationMessageEvent.
     * Sends negotiation messages to brokers or customers.
     *
     * @param event the SalesWhatsAppNegotiationMessageEvent containing event details
     */
    @Async
    @EventListener
    public void handleSalesWhatsAppNegotiationMessageEvent(SalesWhatsAppNegotiationMessageEvent event) {
        ProductBagMappingDTO productBagMappingDTO = super.mapFromProductBagMapping(productBagMappingRepo.findById(event.getProductSaudaResponse().getProductId()).orElse(ProductBagMapping.builder().build()));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing negotiate massage for broker: {}, Name: {}, with price : {} ", broker.getWhatsappNumber(), broker.getName(), event.getProductSaudaResponse().getOfficerNegotiatedPrice());
                record WpRequestBody(
                        String name,
                        String number,
                        Long id,
                        String productName,
                        int count,
                        String prices
                ) {
                }

                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        event.getProductSaudaResponse().getProductId(),
                        productBagMappingDTO.getProductSKU(),
                        event.getProductSaudaResponse().getNegotiationCount(),
                        BigDecimalFormat.format(event.getProductSaudaResponse().getOfficerNegotiatedPrice())
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(negotiateTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp when negotiation template called : {}", responseEntity.getBody());
                log.info("Url : {}, Request Body : {}", negotiateTemplateCallUrl, requestEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                record WpRequestBody(
                        String name,
                        String number,
                        Long id,
                        String productName,
                        String prices
                ) {
                }

                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        customer.getName(),
                        customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber(),
                        event.getProductSaudaResponse().getProductId(),
                        productBagMappingDTO.getProductSKU(),
                        BigDecimalFormat.format(event.getProductSaudaResponse().getOfficerNegotiatedPrice())
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(negotiateTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Preparing negotiate massage for party: {}, Name: {}, with price : {}", customer.getWhatsappNumber(), customer.getName(), event.getProductSaudaResponse().getOfficerNegotiatedPrice());
                log.error("Response from WhatsApp when negotiation template called  : {}", responseEntity.getBody());
            });
        log.info("Handled SalesWhatsAppNegotiationMessageEvent");
    }

    /**
     * Handles the SalesWhatsAppRejectMessageEvent.
     * Sends rejection messages to brokers or customers.
     *
     * @param event the SalesWhatsAppRejectMessageEvent containing event details
     */
    @Async
    @EventListener
    public void handleWhatsAppRejectMessageEvent(SalesWhatsAppRejectMessageEvent event) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ProductBagMappingDTO productBagMapping = super.mapFromProductBagMapping(productBagMappingRepo.findById(event.getProductSaudaResponse().getProductId()).orElse(null));
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                record WpRequestBody(
                        String saudaStatus,
                        String productName,
                        String name,
                        String number
                ) {
                }

                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Reject",
                        productBagMapping.getProductSKU(),
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(rejectTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Preparing Reject message for broker: {}, Name: {}, Response: {}", broker.getWhatsappNumber(), broker.getName(), responseEntity.getBody());
            });

        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                log.info("Preparing Reject message for party: {}, Name: {}", customer.getWhatsappNumber(), customer.getName());

                record WpRequestBody(
                        String saudaStatus,
                        String name,
                        String number
                ) {
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Reject",
                        customer.getName(),
                        customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(rejectTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Preparing Reject message for Customer: {}, Name: {}, Response: {}", customer.getWhatsappNumber(), customer.getName(), responseEntity.getBody());
            });

        log.info("Handled WhatsAppRejectMessageEvent");
    }

    /**
     * Handles the SalesWhatsAppApproveMessageEvent.
     * Sends approval messages to brokers or customers.
     *
     * @param event the SalesWhatsAppApproveMessageEvent containing event details
     */
    @Async
    @EventListener
    public void handleWhatsAppApproveMessageEvent(SalesWhatsAppApproveMessageEvent event) {
        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(event.getProductBhaavBook().getId())
                .orElse(SalesSMSRecord.builder().productBhaavBookId(event.getProductBhaavBook().getId())
                        .brokerIds(List.of())
                        .customerIds(List.of()).build());

        log.info("Broker {}, Customer {}", event.getSendTo().brokerId(), event.getSendTo().customerId());

        ProductBhaavBookDTO productBhaavBookDTO = super.mapFromProductBookEntity(event.getProductBhaavBook());
        ProductBagMappingDTO productBagMapping = super.mapFromProductBagMapping(productBagMappingRepo.findById(event.getProductSaudaResponse().getProductId()).orElse(null));
        record WpRequestBody(
                String saudaStatus,
                String name,
                String number,
                String quantity,
                String pricePerQuintal,
                String deliveryType,
                String date,
                String productName,
                String mill
        ) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String quantity = event.getProductSaudaResponse().getType().equalsIgnoreCase("QUINTAL") ?
                event.getProductSaudaResponse().getQuantityPerQuintal() + " Quintal" :
                event.getProductSaudaResponse().getQuantityPerBag() + " Bag";

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Commit message for broker: {}, Name: {}, with sauda id : {}", broker.getWhatsappNumber(), broker.getName(), event.getProductSaudaResponse().getProductSaudaId());

                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Commit",
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
//                        event.getProductSaudaResponse().getQuantityPerBag().toString(),
                        quantity,
                        String.valueOf(Objects.requireNonNullElse(event.getProductSaudaResponse().getOfficerNegotiatedPrice(), Objects.requireNonNullElse(event.getProductSaudaResponse().getSupplierRequestPrice(), BigDecimal.ZERO))),
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        LocalDate.now().toString(),
                        productBagMapping.getProductSKU(),
                        productBhaavBookDTO.getMill().isEmpty() ? "--" : productBhaavBookDTO.getMill().get(0).getMillName()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(approveTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API: {}", responseEntity.getBody());

                if (!salesSMSRecord.getBrokerIds().contains(event.getSendTo().brokerId())) {
                    salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), event.getSendTo().brokerId()));
                    salesSMSRecordRepo.save(salesSMSRecord);
                }
            });

        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                log.info("Preparing Commit message for Customer: {}, Name: {}, with sauda id : {}", customer.getWhatsappNumber(), customer.getName(), event.getProductSaudaResponse().getProductSaudaId());

                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Commit",
                        customer.getName(),
                        customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber(),
//                        event.getProductSaudaResponse().getQuantityPerBag().toString(),
                        quantity,
                        String.valueOf(Objects.requireNonNullElse(event.getProductSaudaResponse().getOfficerNegotiatedPrice(), Objects.requireNonNullElse(event.getProductSaudaResponse().getSupplierRequestPrice(), BigDecimal.ZERO))),
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        LocalDate.now().toString(),
                        productBagMapping.getProductSKU(),
                        productBhaavBookDTO.getMill().isEmpty() ? "--" : productBhaavBookDTO.getMill().get(0).getMillName()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(approveTemplateCallUrl, HttpMethod.POST, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API: {}", responseEntity.getBody());

                if (!salesSMSRecord.getCustomerIds().contains(event.getSendTo().customerId())) {
                    salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), event.getSendTo().customerId()));
                    salesSMSRecordRepo.save(salesSMSRecord);
                }
            });

        log.info("Handled WhatsAppApproveMessageEvent");
    }

    /**
     * Updates the list of broker IDs by adding a new broker ID.
     * Ensures that the list remains unique.
     *
     * @param brokerIds the existing list of broker IDs
     * @param brokerId  the new broker ID to be added
     * @return a new list containing unique broker IDs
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
