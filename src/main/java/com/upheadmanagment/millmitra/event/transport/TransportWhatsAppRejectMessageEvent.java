/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.transport;

import com.upheadmanagment.millmitra.entity.sauda.transport.TransporterSauda;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Event representing the rejection message to be sent via WhatsApp for transport.
 * This event is triggered when a rejection message is created for sending.
 */
@Getter
public class TransportWhatsAppRejectMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final Long sendTo;
    /**
     * The details of the transporter sauda.
     */
    private final TransporterSauda transporterSauda;

    /**
     * Constructs a new TransportWhatsAppRejectMessageEvent.
     *
     * @param source               The object on which the event initially occurred (never {@code null}).
     * @param sendTo               The recipient of the WhatsApp message.
     * @param productSaudaResponse The details of the transporter sauda.
     */
    public TransportWhatsAppRejectMessageEvent(Object source, Long sendTo, TransporterSauda productSaudaResponse) {
        super(source);
        this.sendTo = sendTo;
        this.transporterSauda = productSaudaResponse;
    }
}
