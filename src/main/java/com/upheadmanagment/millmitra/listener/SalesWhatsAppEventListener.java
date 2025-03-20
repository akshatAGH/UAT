/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
public class SalesWhatsAppEventListener extends BaseService {
    @Qualifier("whatsAppTemplate")
    @Autowired
    private RestTemplate whatsAppTemplate;
    @Autowired
    private SalesSMSRecordRepo salesSMSRecordRepo;

    @Async
    @EventListener
    public void handleSalesWhatsAppNetworkMessageEvent(SalesWhatsAppNetworkMessageEvent event) {
        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(event.getProductBhaavBook().getId())
                .orElse(SalesSMSRecord.builder().productBhaavBookId(event.getProductBhaavBook().getId())
                        .brokerIds(new ArrayList<>())
                        .customerIds(new ArrayList<>()).build());

        String requirementId = generateRequirementId(event.getProductBhaavBook().getId(), event.getProductBhaavBook().getCreatedAt());

        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
            log.info("Sending Individual notification to broker: {}, Name : {}", broker.getId(), broker.getName());
            event.getProductBhaavBookDTO().getProducts().forEach(product -> {
                record WpRequestBody(
                        String reson,
                        String date,
                        String productName,
                        String requirementId,
                        String name,
                        String number,
                        String bhaav
                ) {
                }
                String endPoint = "https://webhooks.botpe.in/webhook/67dbe238746dcfd84f642124";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "initial",
                        LocalDate.now().toString(),
                        product.getProductSKU(),
                        generateRequirementId(product.getId(), product.getCreatedAt()),
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        BigDecimalFormat.format(event.getProductBhaavBook().getProductPriceListPerQuintal().get(product.getId()))
                ), headers);

                log.info(requestEntity.toString());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint, HttpMethod.POST, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API: {}", responseEntity.getBody());
            });
        });
        customerRepo.findAllById(event.getCustomerIds()).forEach(customer -> {
            salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
            log.info("Sending notification to customer: {}, Name : {}", customer.getId(), customer.getName());
        });
        salesSMSRecordRepo.save(salesSMSRecord);
        log.info("Handled SalesWhatsAppNetworkMessageEvent");
    }

    @Async
    @EventListener
    public void handleSalesWhatsAppNegotiationMessageEvent(SalesWhatsAppNegotiationMessageEvent event) {
//        ProductBagMappingDTO productBagMappingDTO = productBagMappingRepo.findById(event.getProductSaudaResponse().getProductId())
//                .orElse(ProductBagMapping.builder());
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing negotiate massage for broker: {}, Name: {}, with price : {} ", broker.getWhatsappNumber(), broker.getName(), event.getProductSaudaResponse().getOfficerNegotiatedPrice());
                record WpRequestBody(
                        String reson,
                        BigDecimal price,
                        String number
                ) {
                }
                String endPoint = "https://webhooks.botpe.in/webhook/67d5992d746dcfd84f62e346";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "negotiation",
                        event.getProductSaudaResponse().getOfficerNegotiatedPrice(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint, HttpMethod.POST, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API: {}", responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().customerId()))
            partyRepo.findById(event.getSendTo().customerId()).ifPresent(party -> {
                log.info("Preparing negotiate massage for party: {}, Name: {}, with price : {}", party.getWhatsappNumber(), party.getName(), event.getProductSaudaResponse().getOfficerNegotiatedPrice());
            });
        log.info("Handled SalesWhatsAppNegotiationMessageEvent");
    }

    @Async
    @EventListener
    public void handleWhatsAppRejectMessageEvent(SalesWhatsAppRejectMessageEvent event) {
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Reject massage for broker: {}, Name: {}", broker.getWhatsappNumber(), broker.getName());
            });
        if (Objects.nonNull(event.getSendTo().customerId()))
            partyRepo.findById(event.getSendTo().customerId()).ifPresent(party -> {
                log.info("Preparing Reject massage for party: {}, Name: {}", party.getWhatsappNumber(), party.getName());
            });
        log.info("Handled WhatsAppRejectMessageEvent");
    }

    @Async
    @EventListener
    public void handleWhatsAppApproveMessageEvent(SalesWhatsAppApproveMessageEvent event) {
        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(event.getProductBhaavBook().getId())
                .orElse(SalesSMSRecord.builder().productBhaavBookId(event.getProductBhaavBook().getId())
                        .brokerIds(List.of())
                        .customerIds(List.of()).build());
        log.info("Broker {}, Customer {}", event.getSendTo().brokerId(), event.getSendTo().customerId());
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                log.info("Preparing Commit massage for broker: {}, Name: {}, with sauda id : {}", broker.getWhatsappNumber(), broker.getName(), event.getProductSaudaResponse().getProductSaudaId());

                record WpRequestBody(
                        String reson,
                        String quantity,
                        String region,
                        String deliveryType,
                        String price,
                        String name,
                        String number
                ) {
                }
                String endPoint = "https://webhooks.botpe.in/webhook/67d5992d746dcfd84f62e346";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "commit",
                        event.getProductSaudaResponse().getQuantityPerBag() + "/per bag",
                        "Delhi NCR",
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        BigDecimalFormat.format(event.getProductSaudaResponse().getOfficerNegotiatedPrice()),
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber()
                ), headers);

                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(endPoint, HttpMethod.POST, requestEntity, JsonNode.class);
                log.error("Response from WhatsApp API: {}", responseEntity.getBody());

                if (!salesSMSRecord.getBrokerIds().contains(event.getSendTo().brokerId())) {
                    salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), event.getSendTo().brokerId()));
                    salesSMSRecordRepo.save(salesSMSRecord);
                }
            });
        if (Objects.nonNull(event.getSendTo().customerId()))
            partyRepo.findById(event.getSendTo().customerId()).ifPresent(party -> {
                log.info("Preparing Commit massage for party: {}, Name: {} with sauda id : {}", party.getWhatsappNumber(), party.getName(), event.getProductSaudaResponse().getProductSaudaId());
                if (!salesSMSRecord.getCustomerIds().contains(event.getSendTo().customerId())) {
                    salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), event.getSendTo().customerId()));
                    salesSMSRecordRepo.save(salesSMSRecord);
                }
            });
        log.info("Handled WhatsAppApproveMessageEvent");
    }

    private List<Long> updateList(List<Long> brokerIds, Long brokerId) {
        HashSet<Long> brokerIdSet = new HashSet<>(brokerIds); // Ensure uniqueness
        System.out.println(brokerIdSet);
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }

    private String generateRequirementId(Long id, LocalDateTime createDateTime) {
        String idString = String.valueOf(id);
        String dateString = createDateTime.format(DateTimeFormatter.ofPattern("yyMMdd"));
        return "REQ" + dateString + idString;
    }

}
