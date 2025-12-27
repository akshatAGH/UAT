/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.notification;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.Supplier;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.event.sales.*;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductBhaavBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class NotificationServiceSales {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private CustomerRepo customerRepo;
    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;
    @Autowired
    private ProductBhaavBookRepo productBhaavBookRepo;
    @Autowired
    private MailSender mailSender;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;

    /**
     * sendNotification - Sends a notification to brokers and customers.
     * Logic: Converts segment IDs to broker and customer IDs, then publishes a Sales WhatsApp network message event.
     *
     * @param productBhaavBook    The ProductBhaavBook entity associated with the notification.
     * @param supplier            The Supplier object containing broker and customer details.
     * @param productBhaavBookDTO The ProductBhaavBookDTO object containing additional details.
     */
    @Async
    public void sendNotification(ProductBhaavBook productBhaavBook, Supplier supplier, ProductBhaavBookDTO productBhaavBookDTO) {
        ArrayList<Long> brokerIds = new ArrayList<>(supplier.brokerIds());
        ArrayList<Long> customerIds = new ArrayList<>(supplier.customerIds());
        if (supplier.segmentIds() != null && !supplier.segmentIds().isEmpty()) {
            convertSegmentToEntity(brokerIds, customerIds, supplier);
        }
        SalesWhatsAppNetworkMessageEvent event = new SalesWhatsAppNetworkMessageEvent(this, productBhaavBookDTO, productBhaavBook, brokerIds, customerIds);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * negotiationMassageSend - Sends a negotiation message.
     * Logic: Publishes a Sales WhatsApp negotiation message event with product details.
     *
     * @param suppliersId          The SuppliersId object representing the recipient.
     * @param productSaudaResponse The ProductSaudaResponse entity containing response details.
     */
    @Async
    public void negotiationMassageSend(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
        ProductBhaavBook productBhaavBook = productBhaavBookRepo.findByIdAndDeletedFalse(productSaudaResponse.getProductBhaavBookId()).orElse(ProductBhaavBook.builder().build());
        SalesWhatsAppNegotiationMessageEvent event = new SalesWhatsAppNegotiationMessageEvent(this, suppliersId, productSaudaResponse, BigDecimal.ONE, productBhaavBook);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendApproveNotification - Sends an approval notification.
     * Logic: Publishes a Sales WhatsApp approval message event with product and approval details.
     * Also sends an email notification to the broker/customer.
     *
     * @param suppliersId          The SuppliersId object representing the recipient.
     * @param productSaudaResponse The ProductSaudaResponse entity containing response details.
     */
    @Async
    public void sendApproveNotification(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
        ProductBhaavBook productBhaavBook = productBhaavBookRepo.findByIdAndDeletedFalse(productSaudaResponse.getProductBhaavBookId()).orElse(ProductBhaavBook.builder().build());

        // Send WhatsApp notification
        SalesWhatsAppApproveMessageEvent event = new SalesWhatsAppApproveMessageEvent(this, suppliersId, productSaudaResponse, productBhaavBook, 0, BigDecimal.ONE, productSaudaResponse.getExpectedDeliveryDate());
        applicationEventPublisher.publishEvent(event);

        // Send Email notification
        sendSalesSaudaEmail(suppliersId, productSaudaResponse);
    }

    /**
     * sendDirectApproveNotification - Sends an approval notification.
     * Logic: Publishes a Sales WhatsApp approval message event with product and approval details.
     * Also sends an email notification to the broker/customer.
     *
     * @param suppliersId              The SuppliersId object representing the recipient.
     * @param purchaseOrderInformation The purchaseOrderInformation entity containing response details.
     */
    @Async
    public void sendDirectApproveNotification(SuppliersId suppliersId, PurchaseOrderInformationDTO purchaseOrderInformation) {
        // Send WhatsApp notification
        SalesWhatsAppDirectApproveMessageEvent event = new SalesWhatsAppDirectApproveMessageEvent(this, suppliersId, purchaseOrderInformation, 0, BigDecimal.ONE, purchaseOrderInformation.getExpectedDeliveryDate());
        applicationEventPublisher.publishEvent(event);

        // Send Email notification for direct sauda
        sendDirectSalesSaudaEmail(suppliersId, purchaseOrderInformation);
    }

    /**
     * sendSalesSaudaEmail - Sends email notification for sales sauda creation.
     * Logic: Retrieves broker/customer details and sends an email with sauda information.
     *
     * @param suppliersId          The SuppliersId object representing the recipient.
     * @param productSaudaResponse The ProductSaudaResponse entity containing sauda details.
     */
    private void sendSalesSaudaEmail(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
        try {
            String productName = productBagMappingRepo.findById(Objects.requireNonNullElse(productSaudaResponse.getProductId(), 0L))
                    .map(pbm -> pbm.getProduct() != null ? pbm.getProduct().getProductName() : "--")
                    .orElse("--");

            String regionName = regionRepo.findById(Objects.requireNonNullElse(productSaudaResponse.getRegionId(), 0L))
                    .map(region -> region.getRegionName())
                    .orElse("--");

            String deliveryType = productSaudaResponse.getDeliveryType() != null ? productSaudaResponse.getDeliveryType().name() : "FOR";

            if (Objects.nonNull(suppliersId.brokerId())) {
                brokerRepo.findById(suppliersId.brokerId()).ifPresent(broker ->
                        mailSender.sendSalesSaudaCreationEmail(
                                broker.getEmail(),
                                broker.getName(),
                                productSaudaResponse.getProductSaudaId(),
                                productName,
                                Objects.requireNonNullElse(productSaudaResponse.getQuantityPerQuintal(), BigDecimal.ZERO),
                                Objects.requireNonNullElse(productSaudaResponse.getProductUnitPrice(), BigDecimal.ZERO),
                                regionName,
                                "Mill Mitra",
                                productSaudaResponse.getExpectedDeliveryDate(),
                                deliveryType
                        )
                );
            }

            if (Objects.nonNull(suppliersId.customerId())) {
                customerRepo.findById(suppliersId.customerId()).ifPresent(customer ->
                        mailSender.sendSalesSaudaCreationEmail(
                                customer.getEmail(),
                                customer.getName(),
                                productSaudaResponse.getProductSaudaId(),
                                productName,
                                Objects.requireNonNullElse(productSaudaResponse.getQuantityPerQuintal(), BigDecimal.ZERO),
                                Objects.requireNonNullElse(productSaudaResponse.getProductUnitPrice(), BigDecimal.ZERO),
                                regionName,
                                "Mill Mitra",
                                productSaudaResponse.getExpectedDeliveryDate(),
                                deliveryType
                        )
                );
            }
        } catch (Exception e) {
            log.error("Error sending sales sauda email notification: {}", e.getMessage(), e);
        }
    }

    /**
     * sendDirectSalesSaudaEmail - Sends email notification for direct sales sauda creation.
     * Logic: Retrieves broker/customer details and sends an email with sauda information.
     *
     * @param suppliersId              The SuppliersId object representing the recipient.
     * @param purchaseOrderInformation The PurchaseOrderInformationDTO containing sauda details.
     */
    private void sendDirectSalesSaudaEmail(SuppliersId suppliersId, PurchaseOrderInformationDTO purchaseOrderInformation) {
        try {
            // Get product name from the first product in the order
            String productName = "--";
            BigDecimal quantity = BigDecimal.ZERO;
            BigDecimal price = BigDecimal.ZERO;

            if (purchaseOrderInformation.getProductRequests() != null && !purchaseOrderInformation.getProductRequests().isEmpty()) {
                var firstProduct = purchaseOrderInformation.getProductRequests().get(0);
                productName = productBagMappingRepo.findById(firstProduct.id())
                        .map(pbm -> pbm.getProduct() != null ? pbm.getProduct().getProductName() : "--")
                        .orElse("--");
                quantity = Objects.requireNonNullElse(firstProduct.quantityPerUnit(), BigDecimal.ZERO);
                price = Objects.requireNonNullElse(firstProduct.productUnitPrice(), BigDecimal.ZERO);
            }

            String regionName = regionRepo.findById(Objects.requireNonNullElse(purchaseOrderInformation.getRegionId(), 0L))
                    .map(region -> region.getRegionName())
                    .orElse("--");

            String deliveryType = purchaseOrderInformation.getDeliveryType() != null ? purchaseOrderInformation.getDeliveryType().name() : "FOR";

            // Get sauda ID from product sauda response
            String saudaId = "--";
            if (purchaseOrderInformation.getProductSaudaResponseId() != null) {
                saudaId = productSaudaResponseRepo.findById(purchaseOrderInformation.getProductSaudaResponseId())
                        .map(ProductSaudaResponse::getProductSaudaId)
                        .orElse("--");
            }

            final String finalProductName = productName;
            final BigDecimal finalQuantity = quantity;
            final BigDecimal finalPrice = price;
            final String finalSaudaId = saudaId;

            if (Objects.nonNull(suppliersId.brokerId())) {
                brokerRepo.findById(suppliersId.brokerId()).ifPresent(broker ->
                        mailSender.sendSalesSaudaCreationEmail(
                                broker.getEmail(),
                                broker.getName(),
                                finalSaudaId,
                                finalProductName,
                                finalQuantity,
                                finalPrice,
                                regionName,
                                "Mill Mitra",
                                purchaseOrderInformation.getExpectedDeliveryDate(),
                                deliveryType
                        )
                );
            }

            if (Objects.nonNull(suppliersId.customerId())) {
                customerRepo.findById(suppliersId.customerId()).ifPresent(customer ->
                        mailSender.sendSalesSaudaCreationEmail(
                                customer.getEmail(),
                                customer.getName(),
                                finalSaudaId,
                                finalProductName,
                                finalQuantity,
                                finalPrice,
                                regionName,
                                "Mill Mitra",
                                purchaseOrderInformation.getExpectedDeliveryDate(),
                                deliveryType
                        )
                );
            }
        } catch (Exception e) {
            log.error("Error sending direct sales sauda email notification: {}", e.getMessage(), e);
        }
    }

    /**
     * sendRejectNotification - Sends a rejection notification.
     * Logic: Publishes a Sales WhatsApp rejection message event.
     *
     * @param suppliersId          The SuppliersId object representing the recipient.
     * @param productSaudaResponse The ProductSaudaResponse entity containing response details.
     */
    @Async
    public void sendRejectNotification(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
        SalesWhatsAppRejectMessageEvent event = new SalesWhatsAppRejectMessageEvent(this, suppliersId, productSaudaResponse);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendNonActiveMassage - Sends a non-active message to brokers or customers.
     * Logic: Logs and sends a message to brokers or customers based on their IDs.
     *
     * @param suppliersId The SuppliersId object containing broker and customer IDs.
     */
    @Async
    public void sendNonActiveMassage(SuppliersId suppliersId) {
        log.info("Sending non active message to Supplier");
        if (suppliersId.brokerId() != null) {
            brokerRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
                log.info("Sending Non Active massage to broker: {}, Name : {}", broker.getId(), broker.getName());
            });
        }
        if (suppliersId.customerId() != null) {
            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
                log.info("Sending Non Active massage to customer: {}, Name : {}", customer.getId(), customer.getName());
            });
        }
    }

    /**
     * convertSegmentToEntity - Converts segment IDs to broker and customer IDs.
     * Logic: Updates broker and customer ID lists based on segmentation data.
     *
     * @param brokerIds   The list of broker IDs to be updated.
     * @param customerIds The list of customer IDs to be updated.
     * @param supplier    The Supplier object containing segment IDs.
     */
    private void convertSegmentToEntity(ArrayList<Long> brokerIds, ArrayList<Long> customerIds, Supplier supplier) {
        segmentationRepo.findAllById(supplier.segmentIds()).forEach(segmentation -> {
            if (segmentation.isBrokerId()) {
                updateList(brokerIds, segmentation.getIds());
            } else if (segmentation.isCustomerId()) {
                updateList(customerIds, segmentation.getIds());
            }
        });
    }

    /**
     * updateList - Updates a list with a new ID.
     * Logic: Ensures uniqueness by merging the original list with the new ID.
     *
     * @param previousIds The original list of IDs to be updated.
     * @param newId       The new ID to be added.
     * @return The updated list of IDs.
     */
    private List<Long> updateList(List<Long> previousIds, Long newId) {
        HashSet<Long> idSet = new HashSet<>(previousIds); // Ensure uniqueness
        idSet.add(newId); // Add the new id
        previousIds.clear();// Clear the list
        previousIds.addAll(idSet); // Update the list
        return previousIds;
    }

    /**
     * updateList - Updates a list with new IDs.
     * Logic: Ensures uniqueness by merging the original list with the new IDs.
     *
     * @param originalIds The original list of IDs to be updated.
     * @param newIds      The new list of IDs to be added.
     */
    private void updateList(List<Long> originalIds, List<Long> newIds) {
        if (newIds != null && originalIds != null) {
            HashSet<Long> idSet = new HashSet<>(originalIds);
            idSet.addAll(newIds);
            originalIds.clear();
            originalIds.addAll(idSet);
        }
    }

}
