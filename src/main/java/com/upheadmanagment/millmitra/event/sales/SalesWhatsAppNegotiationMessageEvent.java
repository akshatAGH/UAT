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

/**
 * Event representing the negotiation message to be sent via WhatsApp.
 * This event is triggered when a negotiation message is created for sending.
 */
@Getter
public class SalesWhatsAppNegotiationMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final SuppliersId sendTo;
    /**
     * The response details of the product Sauda.
     */
    private final ProductSaudaResponse productSaudaResponse;
    /**
     * The price of the product, formatted as a string.
     */
    private final String price;
    /**
     * The Bhaav book details of the product.
     */
    private final ProductBhaavBook productBhaavBook;

    /**
     * Constructs a new SalesWhatsAppNegotiationMessageEvent.
     *
     * @param source               The object on which the event initially occurred (never {@code null}).
     * @param sendTo               The recipient of the WhatsApp message.
     * @param productSaudaResponse The response details of the product Sauda.
     * @param price                The price of the product.
     * @param productBhaavBook     The Bhaav book details of the product.
     */
    public SalesWhatsAppNegotiationMessageEvent(Object source, SuppliersId sendTo, ProductSaudaResponse productSaudaResponse, BigDecimal price, ProductBhaavBook productBhaavBook) {
        super(source);
        this.sendTo = sendTo;
        this.productSaudaResponse = productSaudaResponse;
        this.productBhaavBook = productBhaavBook;
        this.price = BigDecimalFormat.format(price);
    }
}