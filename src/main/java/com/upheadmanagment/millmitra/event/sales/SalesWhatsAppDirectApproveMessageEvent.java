/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Event representing the approval of a sale message to be sent via WhatsApp.
 * This event is triggered when a sale message is approved for sending.
 */
@Getter
public class SalesWhatsAppDirectApproveMessageEvent extends ApplicationEvent {

    /**
     * The recipient of the WhatsApp message.
     */
    private final SuppliersId sendTo;

    /**
     * The response details of the product Sauda.
     */
    private final PurchaseOrderInformationDTO purchaseOrderInformationDTO;

    /**
     * The truck number associated with the sale transaction.
     */
    private final int truckNumber;

    /**
     * The price of the product, formatted as a string.
     */
    private final String price;

    /**
     * The delivery date of the product, formatted as a string (YYYY-MM-DD).
     */
    private final String DeliveryDate;

    /**
     * Constructs a new SalesWhatsAppDirectApproveMessageEvent.
     *
     * @param source                      The object on which the event initially occurred (never {@code null}).
     * @param sendTo                      The recipient of the WhatsApp message.
     * @param purchaseOrderInformationDTO The response details of the product Sauda.
     * @param truckNumber                 The truck number associated with the sale transaction.
     * @param price                       The price of the product as a BigDecimal.
     * @param DeliveryDate                The delivery date of the product as a LocalDateTime.
     */
    public SalesWhatsAppDirectApproveMessageEvent(Object source, SuppliersId sendTo, PurchaseOrderInformationDTO purchaseOrderInformationDTO, int truckNumber, BigDecimal price, LocalDateTime DeliveryDate) {
        super(source);
        this.sendTo = sendTo;
        this.purchaseOrderInformationDTO = purchaseOrderInformationDTO;
        this.truckNumber = truckNumber;
        this.price = BigDecimalFormat.format(price);
        this.DeliveryDate = DeliveryDate.toLocalDate().toString();
    }
}