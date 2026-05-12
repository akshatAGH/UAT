/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.dto.request_response.botpe.BotPeRequireField;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.entity.notification.SalesSMSRecord;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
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
import java.util.*;
import java.util.stream.Collectors;

/**
 * Listener for handling various WhatsApp-related sale events.
 * This class listens to events and sends appropriate WhatsApp messages
 * to brokers and customers based on the event type.
 */
@Slf4j
@Component
public class SalesWhatsAppEventListener extends BaseService {
//    private final String BOTPE_API_URL = "https://mimt.botpe.in";
    private final String BOTPE_API_URL = "https://sqyxladlprpyyadtmppm.supabase.co";
    private final String INTAKE_FORM_API_URL = BOTPE_API_URL + "/functions/v1/intake-form";
    private final String INTAKE_FORM_BEARER_TOKEN = "A7fK9xQ2LmP8zR4vT6YcW";
    // Legacy URL constants kept for reference only – all traffic now flows through BOTPE_API_URL
    private final String WHATSAPP_INIT_URL = BOTPE_API_URL;
    private final String WHATSAPP_NEGOTIATE_URL = BOTPE_API_URL;
    private final String WHATSAPP_REJECT_URL = BOTPE_API_URL;
    private final String WHATSAPP_ACCEPT_URL = BOTPE_API_URL;
    private final String WHATSAPP_DIRECT_ACCEPT_URL = BOTPE_API_URL;

    // ── Static requireField arrays (Mill Mitra → BotPe) ──────────────────────
    /** Sales Init: quantity · price · expectedDeliveryDate · partyName · deliveryType · region */
    private static final List<BotPeRequireField> SALES_INIT_REQUIRE_FIELD = List.of(
            new BotPeRequireField("quantity",     1,    null, "mt"),
            new BotPeRequireField("price",        null, null, "rs"),
            new BotPeRequireField("expectedDeliveryDate", null, null, "date"),
            new BotPeRequireField("partyName",    null, null, "text"),
            new BotPeRequireField("deliveryType", null, null, "enum"),
            new BotPeRequireField("region",       null, null, "enum")
    );

    /** Sales Nego: quantity · price */
    private static final List<BotPeRequireField> SALES_NEGO_REQUIRE_FIELD = List.of(
            new BotPeRequireField("quantity", 1,    null, "mt"),
            new BotPeRequireField("price",   null, null, "rs")
    );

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

        // ── Build products (id, name, rate) ─────────────────
        record BotPeProduct(Long id, String name, BigDecimal rate) {}
        ProductBhaavBook productBhaavBook = event.getProductBhaavBook();
        Map<Long, BigDecimal> priceMap = Objects.requireNonNullElse(productBhaavBook.getProductPriceListPerQuintal(), Map.of());
        List<BotPeProduct> products = productBagMappingRepo.findAllById(productBhaavBook.getProductIds())
                .stream()
                .map(mapping -> {
                    ProductBagMappingDTO dto = super.mapFromProductBagMapping(mapping);
                    BigDecimal rate = priceMap.getOrDefault(mapping.getId(), BigDecimal.ZERO);
                    return new BotPeProduct(
                            mapping.getId(),
                            dto.getProductSKU(),
                            rate
                    );
                })
                .collect(Collectors.toList());

        // ── Build regionList ──────────────────────────────────────────────────
        record BotPeRegionItem(Long id, String regionName, String regionNameHindi) {}
        List<BotPeRegionItem> regionList = regionRepo.findAllByDeletedFalse()
                .stream()
                .map(r -> new BotPeRegionItem(r.getId(), r.getRegionName(), r.getRegionNameHindi()))
                .collect(Collectors.toList());

        // All original fields preserved + new BotPe integration fields
        record WpRequestBody(
                String mobileNumber,
                String event_type,
                String source,
                String requirementId,
                List<BotPeRequireField> requireField,
                List<BotPeProduct> products,
                List<BotPeRegionItem> regionList
        ) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + INTAKE_FORM_BEARER_TOKEN);

        brokerRepo.findAllById(event.getBrokerIds()).forEach(broker -> {
            if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                return;
            }
            salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
            String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    formattedPhone,
                    "new",
                    "sales",
                    requirementId,
                    SALES_INIT_REQUIRE_FIELD,
                    products,
                    regionList
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Initial WhatsApp API Called Broker Name: {}, Url: {}, Response: {}", broker.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
        });
        customerRepo.findAllById(event.getCustomerIds()).forEach(customer -> {
            if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                log.info("Skipping WhatsApp message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                return;
            }
            salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
            String formattedPhone = customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber();
            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                    formattedPhone,
                    "new",
                    "sales",
                    requirementId,
                    SALES_INIT_REQUIRE_FIELD,
                    products,
                    regionList
            ), headers);
            log.info("Initial WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
            log.info("Initial WhatsApp API Called Customer Name: {}, Url: {}, Response: {}", customer.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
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
        headers.set("Authorization", "Bearer " + INTAKE_FORM_BEARER_TOKEN);
        record NegoHistoryEntry(int round, String by, BigDecimal price, String at) {}
        record ProductItem(Long id, String name, BigDecimal rate) {}
        // BotPe Sales Nego format
        record WpRequestBody(
                String mobileNumber,
                String event_type,
                String source,
                String requirementId,
                Long productId,
                List<ProductItem> products,
                BigDecimal price,
                int round,
                int maxRounds,
                List<NegoHistoryEntry> history,
                List<BotPeRequireField> requireField
        ) {
        }

        int negoCount = event.getProductSaudaResponse().getNegotiationCount();
        int prevRound = Math.max(1, negoCount - 1);
        BigDecimal counterPrice = Objects.requireNonNullElse(
                event.getProductSaudaResponse().getOfficerNegotiatedPrice(),
                Objects.requireNonNullElse(event.getProductSaudaResponse().getLatestResponsePrice(), BigDecimal.ZERO)
        );
        List<NegoHistoryEntry> history = new ArrayList<>();
        if (event.getProductSaudaResponse().getLatestResponsePrice() != null) {
            history.add(new NegoHistoryEntry(prevRound, "seller", event.getProductSaudaResponse().getLatestResponsePrice(), null));
        }
        if (event.getProductSaudaResponse().getOfficerNegotiatedPrice() != null) {
            history.add(new NegoHistoryEntry(prevRound, "buyer", event.getProductSaudaResponse().getOfficerNegotiatedPrice(), null));
        }
        List<ProductItem> products = List.of(new ProductItem(
                event.getProductSaudaResponse().getProductId(),
                productBagMappingDTO.getProductSKU(),
                Objects.requireNonNullElse(event.getProductSaudaResponse().getLatestResponsePrice(), BigDecimal.ZERO)
        ));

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
                        "sales",
                        generateRequirementId(event.getProductSaudaResponse().getProductBhaavBookId(), event.getProductSaudaResponse().getCreatedAt()),
                        event.getProductSaudaResponse().getProductId(),
                        products,
                        counterPrice,
                        negoCount,
                        3,
                        history,
                        SALES_NEGO_REQUIRE_FIELD
                ), headers);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Negotiation WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
            });
        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp negotiation message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                    return;
                }
                String formattedPhone = customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        formattedPhone,
                        "nego",
                        "sales",
                        generateRequirementId(event.getProductSaudaResponse().getProductBhaavBookId(), event.getProductSaudaResponse().getCreatedAt()),
                        event.getProductSaudaResponse().getProductId(),
                        products,
                        counterPrice,
                        negoCount,
                        3,
                        history,
                        SALES_NEGO_REQUIRE_FIELD
                ), headers);
                log.info("Negotiation WhatsApp API Request Body [URL: {}]: {}", INTAKE_FORM_API_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(INTAKE_FORM_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Negotiation WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), INTAKE_FORM_API_URL, responseEntity.getBody());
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
        // All original fields preserved + new BotPe integration fields
        record WpRequestBody(
                String id,
                String event_type,
                String source,
                String saudaStatus,
                String productName,
                String name,
                String phone
        ) {
        }
        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        generateRequirementId(event.getProductSaudaResponse().getProductBhaavBookId(), event.getProductSaudaResponse().getCreatedAt()),
                        "sales_reject",
                        "millmitra",
                        "Reject",
                        productBagMapping.getProductSKU(),
                        broker.getName(),
                        formattedPhone
                ), headers);
                log.info("Reject WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Reject WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), BOTPE_API_URL, responseEntity.getBody());
            });

        if (Objects.nonNull(event.getSendTo().customerId()))
            customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp reject message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                    return;
                }
                String formattedPhone = customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        generateRequirementId(event.getProductSaudaResponse().getProductBhaavBookId(), event.getProductSaudaResponse().getCreatedAt()),
                        "sales_reject",
                        "millmitra",
                        "Reject",
                        productBagMapping.getProductSKU(),
                        customer.getName(),
                        formattedPhone
                ), headers);
                log.info("Reject WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Reject WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), BOTPE_API_URL, responseEntity.getBody());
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
        // All original fields preserved + new BotPe integration fields
        record WpRequestBody(
                String id,
                String event_type,
                String source,
                String saudaStatus,
                String name,
                String phone,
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

        String reqId = generateRequirementId(event.getProductBhaavBook().getId(), event.getProductBhaavBook().getCreatedAt());

        if (Objects.nonNull(event.getSendTo().brokerId()))
            brokerRepo.findById(event.getSendTo().brokerId()).ifPresent(broker -> {
                if (isDemoWhatsappNumber(broker.getWhatsappNumber())) {
                    log.info("Skipping WhatsApp approve message to broker '{}' – demo number detected: {}", broker.getName(), broker.getWhatsappNumber());
                    return;
                }
                String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        reqId,
                        "sales_accept",
                        "millmitra",
                        "Commit",
                        broker.getName(),
                        formattedPhone,
                        quantity,
                        BigDecimalFormat.format(saudaPrice),
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        event.getDeliveryDate(),
                        productBagMapping.getProductSKU(),
                        productBhaavBookDTO.getMill().isEmpty() ? "--" : productBhaavBookDTO.getMill().get(0).getMillName()
                ), headers);
                log.info("Approve WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Approve WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), BOTPE_API_URL, responseEntity.getBody());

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
                String formattedPhone = customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber();
                HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                        reqId,
                        "sales_accept",
                        "millmitra",
                        "Commit",
                        customer.getName(),
                        formattedPhone,
                        quantity,
                        BigDecimalFormat.format(saudaPrice),
                        event.getProductSaudaResponse().getDeliveryType().name(),
                        event.getDeliveryDate(),
                        productBagMapping.getProductSKU(),
                        productBhaavBookDTO.getMill().isEmpty() ? "--" : productBhaavBookDTO.getMill().get(0).getMillName()
                ), headers);
                log.info("Approve WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                log.info("Approve WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), BOTPE_API_URL, responseEntity.getBody());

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
        ProductBhaavBookDTO productBhaavBookDTO = event.getPurchaseOrderInformationDTO().getProductBhaavBook(); // kept for potential future use
        // All original fields preserved + new BotPe integration fields
        record WpRequestBody(
                String id,
                String event_type,
                String source,
                String name,
                String phone,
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
                            String formattedPhone = broker.getWhatsappNumber().length() > 10 && broker.getWhatsappNumber().contains("91") ? broker.getWhatsappNumber() : "91" + broker.getWhatsappNumber();
                            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                                    event.getPurchaseOrderInformationDTO().getPurchaseOrderNumber(),
                                    "sales_accept",
                                    "millmitra",
                                    broker.getName(),
                                    formattedPhone,
                                    productInfo.getProduct().getProductSku(),
                                    quantity,
                                    String.valueOf(Objects.requireNonNullElse(productInfo.getProduct().getSaudaAmount(), BigDecimal.ZERO)),
                                    event.getPurchaseOrderInformationDTO().getDeliveryType().name(),
                                    event.getDeliveryDate(),
                                    mills.isEmpty() ? "--" : mills.get(0).getMillName()
                            ), headers);
                            log.info("Direct WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                            log.info("Direct WhatsApp API Called Broker Name: {}, Url: {},  Response: {}", broker.getName(), BOTPE_API_URL, responseEntity.getBody());
                        });

                    if (Objects.nonNull(event.getSendTo().customerId()))
                        customerRepo.findById(event.getSendTo().customerId()).ifPresent(customer -> {
                            if (isDemoWhatsappNumber(customer.getWhatsappNumber())) {
                                log.info("Skipping WhatsApp direct-approve message to customer '{}' – demo number detected: {}", customer.getName(), customer.getWhatsappNumber());
                                return;
                            }
                            String formattedPhone = customer.getWhatsappNumber().length() > 10 && customer.getWhatsappNumber().contains("91") ? customer.getWhatsappNumber() : "91" + customer.getWhatsappNumber();
                            HttpEntity<WpRequestBody> requestEntity = new HttpEntity<>(new WpRequestBody(
                                    event.getPurchaseOrderInformationDTO().getPurchaseOrderNumber(),
                                    "sales_accept",
                                    "millmitra",
                                    customer.getName(),
                                    formattedPhone,
                                    productInfo.getProduct().getProductSku(),
                                    quantity,
                                    String.valueOf(Objects.requireNonNullElse(productInfo.getProduct().getSaudaAmount(), BigDecimal.ZERO)),
                                    event.getPurchaseOrderInformationDTO().getDeliveryType().name(),
                                    event.getDeliveryDate(),
                                    mills.isEmpty() ? "--" : mills.get(0).getMillName()
                            ), headers);
                            log.info("Direct WhatsApp API Request Body [URL: {}]: {}", BOTPE_API_URL, requestEntity.getBody());
                            ResponseEntity<JsonNode> responseEntity = whatsAppTemplate.exchange(BOTPE_API_URL, HttpMethod.POST, requestEntity, JsonNode.class);
                            log.info("Direct WhatsApp API Called Customer Name: {}, Url: {},  Response: {}", customer.getName(), BOTPE_API_URL, responseEntity.getBody());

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
