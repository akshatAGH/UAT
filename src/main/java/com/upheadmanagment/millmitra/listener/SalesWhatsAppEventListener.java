/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.notification.SalesSMSRecord;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.event.sales.*;
import com.upheadmanagment.millmitra.repository.sauda.sales.SalesSMSRecordRepo;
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
 * Listener for handling various WhatsApp-related sale events.
 * This class listens to events and sends appropriate WhatsApp messages
 * to brokers and customers based on the event type.
 */
@Slf4j
@Component
public class SalesWhatsAppEventListener extends BaseService {
    private final String WHATSAPP_INIT_URL = "https://webhooks.botpe.in/webhook/682c7dc89c7a4c559db7a966";
    private final String WHATSAPP_NEGOTIATE_URL = "https://webhooks.botpe.in/bot/inbound/684039581d1fd0c920ab661e";
    //    private final String WHATSAPP_REJECT_URL = "https://webhooks.botpe.in/webhook/683580711eff33b6f1b72124";
    private final String WHATSAPP_REJECT_URL = "https://webhooks.botpe.in/webhook/684043221d1fd0c920ab6bef";
    private final String WHATSAPP_ACCEPT_URL = "https://webhooks.botpe.in/webhook/684043221d1fd0c920ab6bef";
    private final String WHATSAPP_DIRECT_ACCEPT_URL = "https://webhooks.botpe.in/webhook/684d7aaf1d1fd0c920afb4ca";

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
        record WpRequestBody(
                String date,
                String requirementId,
                String name,
                String number,
                String mill
        ) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                return;
            }
            salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    LocalDate.now().toString(),
                    requirementId,
                    broker.getName(),
                    broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                    (long) event.getProductBhaavBookDTO().getMill().size() == 0 ? "--" : event.getProductBhaavBookDTO().getMill().get(0).getMillName()
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_INIT_URL, requestEntity.getBody());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_INIT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Initial WhatsApp API Called Broker Name: {}, Url: {}, Response: {}", broker.getName(), WHATSAPP_INIT_URL, responseEntity.getBody());
        });
        customerRepo.findAllById(event.getCustomerIds()).forEach(customer -> {
            if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                return;
            }
            salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    LocalDate.now().toString(),
                    requirementId,
                    customer.getName(),
                    customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber(),
                    (long) event.getProductBhaavBookDTO().getMill().size() == 0 ? "--" : event.getProductBhaavBookDTO().getMill().get(0).getMillName()
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_INIT_URL, requestEntity.getBody());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_INIT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Initial WhatsApp API Called Customer Name: {}, Url: {}, Response: {}", customer.getName(), WHATSAPP_INIT_URL, responseEntity.getBody());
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
        record WpRequestBody(
                String name,
                String number,
                Long id,
                String productName,
                int count,
                String prices
        ) {
        }

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                        event.getProductSaudaResponse().getProductId(),
                        productBagMappingDTO.getProductSKU(),
                        event.getProductSaudaResponse().getNegotiationCount(),
                        BigDecimalFormat.format(event.getProductSaudaResponse().getOfficerNegotiatedPrice())
                ), headers);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_NEGOTIATE_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_NEGOTIATE_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Negotiation WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_NEGOTIATE_URL, responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        customer.getName(),
                        customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber(),
                        event.getProductSaudaResponse().getProductId(),
                        productBagMappingDTO.getProductSKU(),
                        event.getProductSaudaResponse().getNegotiationCount(),
                        BigDecimalFormat.format(event.getProductSaudaResponse().getOfficerNegotiatedPrice())
                ), headers);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_NEGOTIATE_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_NEGOTIATE_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Negotiation WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), WHATSAPP_NEGOTIATE_URL, responseEntity.getBody());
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
        record WpRequestBody(
                String saudaStatus,
                String productName,
                String name,
                String number
        ) {
        }
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Reject",
                        productBagMapping.getProductSKU(),
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber()
                ), headers);
                log.info("Reject WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_REJECT_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_REJECT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Reject WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_REJECT_URL, responseEntity.getBody());
            });

        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Reject",
                        productBagMapping.getProductSKU(),
                        customer.getName(),
                        customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber()
                ), headers);
                log.info("Reject WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_REJECT_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_REJECT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Reject WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), WHATSAPP_REJECT_URL, responseEntity.getBody());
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

        BigDecimal saudaPrice = event.getProductSaudaResponse().getDeliveryType().equals(DeliveryType.EX_MILL) ? event.getProductSaudaResponse().getLatestResponsePrice()
                : Objects.requireNonNullElse(event.getProductSaudaResponse().getLatestResponsePrice(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(event.getProductSaudaResponse().getFreightUnitPrice(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(event.getProductSaudaResponse().getAdditionalExpensivenessPrice(), BigDecimal.ZERO));

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp approve message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Commit",
                        broker.getName(),
                        broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
//                        event.getProductSaudaResponse().getQuantityPerBag().toString(),
                        quantity,
//                        String.valueOf(Objects.requireNonNullElse(event.getProductSaudaResponse().getOfficerNegotiatedPrice(), Objects.requireNonNullElse(event.getProductSaudaResponse().getSupplierRequestPrice(), BigDecimal.ZERO))),
                        BigDecimalFormat.format(saudaPrice),
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        event.getDeliveryDate(),
                        productBagMapping.getProductSKU(),
                        productBhaavBookDTO.getMill().isEmpty() ? "--" : productBhaavBookDTO.getMill().get(0).getMillName()
                ), headers);
                log.info("Approve WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_ACCEPT_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_ACCEPT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Approve WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_ACCEPT_URL, responseEntity.getBody());

                if (!salesSMSRecord.getBrokerIds().contains(event.getSendTo().brokerId())) {
                    salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), event.getSendTo().brokerId()));
                    salesSMSRecordRepo.save(salesSMSRecord);
                }
            });

        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp approve message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                    return;
                }
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        "Commit",
                        customer.getName(),
                        customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber(),
//                        event.getProductSaudaResponse().getQuantityPerBag().toString(),
                        quantity,
//                        String.valueOf(Objects.requireNonNullElse(event.getProductSaudaResponse().getOfficerNegotiatedPrice(), Objects.requireNonNullElse(event.getProductSaudaResponse().getSupplierRequestPrice(), BigDecimal.ZERO))),
                        BigDecimalFormat.format(saudaPrice),
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        event.getDeliveryDate(),
                        productBagMapping.getProductSKU(),
                        productBhaavBookDTO.getMill().isEmpty() ? "--" : productBhaavBookDTO.getMill().get(0).getMillName()
                ), headers);
                log.info("Approve WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_ACCEPT_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_ACCEPT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Approve WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), WHATSAPP_ACCEPT_URL, responseEntity.getBody());

                if (!salesSMSRecord.getCustomerIds().contains(event.getSendTo().customerId())) {
                    salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), event.getSendTo().customerId()));
                    salesSMSRecordRepo.save(salesSMSRecord);
                }
            });

        log.info("Handled WhatsAppApproveMessageEvent");
    }

    /**
     * Handles the SalesWhatsAppDirectApproveMessageEvent.
     * Sends approval messages to brokers or customers.
     *
     * @param event the SalesWhatsAppDirectApproveMessageEvent containing event details
     */
    @Async
    @EventListener
    public void handleWhatsAppDirectApproveMessageEvent(SalesWhatsAppDirectApproveMessageEvent event) {
        ProductBhaavBookDTO productBhaavBookDTO = event.getPurchaseOrderInformationDTO().getProductBhaavBook();
//        ProductBagMappingDTO productSaudaResponseDTO = super.mapFromProductBagMapping(productBagMappingRepo.findById(event.getProductSaudaResponse().getProductId()).orElse(null));
        record WpRequestBody(
                String name,
                String number,
                String productName,
                String quantity,
                String pricePerQuintal,
                String deliveryType,
                String date,
                String mill
        ) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);


        List<MillDTO> mills = millRepo.findAllById(event.getPurchaseOrderInformationDTO().getAssociatedMillIds()).stream().filter(e -> !e.isDeleted())
                .map(super::mapFromMillEntity).toList();

        event.getPurchaseOrderInformationDTO().getProduct().forEach(
                productInfo -> {
                    String quantity = productInfo.getProduct().getType().equalsIgnoreCase("QUINTAL") ?
                            productInfo.getProduct().getQuantityPerUnit() + " Quintal" :
                            productInfo.getProduct().getQuantityPerBag() + " Bag";


                    if (Objects.nonNull(event.getSendTo().brokerId()))
                        brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                            if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                                log.info("Skipping WhatsApp direct-approve message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                                return;
                            }
                            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                                    broker.getName(),
                                    broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber(),
                                    productInfo.getProduct().getProductSku(),
                                    quantity,
//                                    String.valueOf(Objects.requireNonNullElse(event.getPurchaseOrderInformationDTO().getTotalAmount(), BigDecimal.ZERO)),
                                    String.valueOf(Objects.requireNonNullElse(productInfo.getProduct().getSaudaAmount(), BigDecimal.ZERO)),
                                    event.getPurchaseOrderInformationDTO().getDeliveryType().name(),
                                    event.getDeliveryDate(),
                                    mills.isEmpty() ? "--" : mills.get(0).getMillName()
                            ), headers);
                            log.info("Direct WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_DIRECT_ACCEPT_URL, requestEntity.getBody());
                            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_DIRECT_ACCEPT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                            log.info("Direct WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), WHATSAPP_DIRECT_ACCEPT_URL, responseEntity.getBody());
                        });

                    if (Objects.nonNull(event.getSendTo().customerId()))
                        customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                            if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                                log.info("Skipping WhatsApp direct-approve message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                                return;
                            }
                            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                                    customer.getName(),
                                    customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber(),
                                    productInfo.getProduct().getProductSku(),
                                    quantity,
//                                    String.valueOf(Objects.requireNonNullElse(event.getPurchaseOrderInformationDTO().getTotalAmount(), BigDecimal.ZERO)),
                                    String.valueOf(Objects.requireNonNullElse(productInfo.getProduct().getSaudaAmount(), BigDecimal.ZERO)),
                                    event.getPurchaseOrderInformationDTO().getDeliveryType().name(),
                                    event.getDeliveryDate(),
                                    mills.isEmpty() ? "--" : mills.get(0).getMillName()
                            ), headers);
                            log.info("Direct WhatsApp API Request Body [URL: {}]: {}", WHATSAPP_DIRECT_ACCEPT_URL, requestEntity.getBody());
                            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(WHATSAPP_DIRECT_ACCEPT_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                            log.info("Direct WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), WHATSAPP_DIRECT_ACCEPT_URL, responseEntity.getBody());

                        });

                }
        );


        log.info("Handled handleWhatsAppDirectApproveMessageEvent");
    }

    /**
     * Updates the list of broker IDs by adding a new broker ID.
     * Ensures that the list remains unique.
     *
     * @param brokerIds the existing list of broker IDs
     * @param brokerId  the new broker ID to be added
     * @return a new list containing unique broker IDs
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
        System.out.println(brokerIdSet);
        brokerIdSet.add(brokerId); // Add the new brokerId
        return new ArrayList<>(brokerIdSet); // Return a mutable list
    }

}
