/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.purchase;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavResponse;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Event representing the negotiation message to be sent via WhatsApp.
 * This event is triggered when a negotiation message is created for sending in purchase flow.
 */
@Getter
public class WhatsAppNegotiationMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final PurchaseSuppliersId sendTo;
    /**
     * The response details of the bhaav.
     */
    private final BhaavResponse bhaavResponse;

    /**
     * Constructs a new WhatsAppNegotiationMessageEvent.
     *
     * @param source        The object on which the event initially occurred (never {@code null}).
     * @param sendTo        The recipient of the WhatsApp message.
     * @param bhaavResponse The response details of the bhaav.
     */
    public WhatsAppNegotiationMessageEvent(Object source, PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse) {
        super(source);
        this.sendTo = sendTo;
        this.bhaavResponse = bhaavResponse;
    }
}