/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.purchase;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Event representing the approval message to be sent via WhatsApp.
 * This event is triggered when an approval message is created for sending in purchase flow.
 */
@Getter
public class WhatsAppDirectApproveMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final PurchaseSuppliersId sendTo;
    /**
     * The response details of the bhaav.
     */
    private final BhaavResponse bhaavResponse;
    /**
     * The sauda book details.
     */
    private final SaudaBook saudaBook;
    /**
     * The truck number.
     */
    private final int truckNumber;
    /**
     * The price of the product, formatted as a string.
     */
    private final String price;
    /**
     * The delivery date.
     */
    private final String DeliveryDate;
    /**
     * The mill ID associated with the sauda.
     */
    private final Long millId;
    /**
     * The sauda ID associated with the sauda.
     */
    private final String saudaId;

    /**
     * Constructs a new WhatsAppDirectApproveMessageEvent.
     *
     * @param source        The object on which the event initially occurred (never {@code null}).
     * @param sendTo        The recipient of the WhatsApp message.
     * @param bhaavResponse The response details of the bhaav.
     * @param saudaBook     The sauda book details.
     * @param truckNumber   The truck number.
     * @param price         The price of the product.
     * @param DeliveryDate  The delivery date.
     */
    public WhatsAppDirectApproveMessageEvent(Object source, PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse,
                                             SaudaBook saudaBook, int truckNumber, BigDecimal price, LocalDateTime DeliveryDate,
                                             Long millId, String saudaId) {
        super(source);
        this.sendTo = sendTo;
        this.bhaavResponse = bhaavResponse;
        this.saudaBook = saudaBook;
        this.truckNumber = truckNumber;
        this.price = BigDecimalFormat.format(price);
        this.DeliveryDate = DeliveryDate.toLocalDate().toString();
        this.millId = millId;
        this.saudaId = saudaId;
    }
}