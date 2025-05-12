/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.records.Supplier;
import com.upheadmanagment.millmitra.dto.records.SuppliersId;
import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.event.SalesWhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.SalesWhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.SalesWhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.SalesWhatsAppRejectMessageEvent;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
import com.upheadmanagment.millmitra.repository.CustomerRepo;
import com.upheadmanagment.millmitra.repository.ProductBhaavBookRepo;
import com.upheadmanagment.millmitra.repository.SegmentationRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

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
     *
     * @param suppliersId          The SuppliersId object representing the recipient.
     * @param productSaudaResponse The ProductSaudaResponse entity containing response details.
     */
    @Async
    public void sendApproveNotification(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
        ProductBhaavBook productBhaavBook = productBhaavBookRepo.findByIdAndDeletedFalse(productSaudaResponse.getProductBhaavBookId()).orElse(ProductBhaavBook.builder().build());
        SalesWhatsAppApproveMessageEvent event = new SalesWhatsAppApproveMessageEvent(this, suppliersId, productSaudaResponse, productBhaavBook, 0, BigDecimal.ONE, LocalDateTime.now());
        applicationEventPublisher.publishEvent(event);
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
     * sendDirectDispatchNotification - Sends a direct dispatch notification.
     * Logic: Logs and sends a direct dispatch message to brokers or customers based on their IDs.
     *
     * @param suppliersId              The SuppliersId object containing broker and customer IDs.
     * @param purchaseOrderInformation The PurchaseOrderInformation entity containing order details.
     */
    @Async
    public void sendDirectDispatchNotification(SuppliersId suppliersId, PurchaseOrderInformation purchaseOrderInformation) {
        if (suppliersId.brokerId() != null) {
            brokerRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
                log.info("Sending Direct Dispatch massage to broker: {}, Name : {}", broker.getId(), broker.getName());
            });
        }
        if (suppliersId.customerId() != null) {
            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
                log.info("Sending Direct Dispatch massage to customer: {}, Name : {}", customer.getId(), customer.getName());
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
