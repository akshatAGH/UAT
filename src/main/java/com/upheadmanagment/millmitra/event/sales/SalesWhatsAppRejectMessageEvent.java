/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.sales;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Event representing the rejection of a sale message to be sent via WhatsApp.
 * This event is triggered when a sale message is rejected for sending.
 */
@Getter
public class SalesWhatsAppRejectMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final SuppliersId sendTo;
    /**
     * The response details of the product Sauda.
     */
    private final ProductSaudaResponse productSaudaResponse;

    /**
     * Constructs a new SalesWhatsAppRejectMessageEvent.
     *
     * @param source               The object on which the event initially occurred (never {@code null}).
     * @param sendTo               The recipient of the WhatsApp message.
     * @param productSaudaResponse The response details of the product Sauda.
     */
    public SalesWhatsAppRejectMessageEvent(Object source, SuppliersId sendTo, ProductSaudaResponse productSaudaResponse) {
        super(source);
        this.sendTo = sendTo;
        this.productSaudaResponse = productSaudaResponse;
    }
}
