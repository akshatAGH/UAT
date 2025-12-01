/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.sales;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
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
public class SalesWhatsAppApproveMessageEvent extends ApplicationEvent {

    /**
     * The recipient of the WhatsApp message.
     */
    private final SuppliersId sendTo;

    /**
     * The response details of the product Sauda.
     */
    private final ProductSaudaResponse productSaudaResponse;

    /**
     * The Bhaav book details of the product.
     */
    private final ProductBhaavBook productBhaavBook;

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
     * Constructs a new SalesWhatsAppApproveMessageEvent.
     *
     * @param source               The object on which the event initially occurred (never {@code null}).
     * @param sendTo               The recipient of the WhatsApp message.
     * @param productSaudaResponse The response details of the product Sauda.
     * @param productBhaavBook     The Bhaav book details of the product.
     * @param truckNumber          The truck number associated with the sale transaction.
     * @param price                The price of the product as a BigDecimal.
     * @param DeliveryDate         The delivery date of the product as a LocalDateTime.
     */
    public SalesWhatsAppApproveMessageEvent(Object source, SuppliersId sendTo, ProductSaudaResponse productSaudaResponse, ProductBhaavBook productBhaavBook, int truckNumber, BigDecimal price, LocalDateTime DeliveryDate) {
        super(source);
        this.sendTo = sendTo;
        this.productSaudaResponse = productSaudaResponse;
        this.productBhaavBook = productBhaavBook;
        this.truckNumber = truckNumber;
        this.price = BigDecimalFormat.format(price);
        this.DeliveryDate = DeliveryDate.toLocalDate().toString();
    }
}