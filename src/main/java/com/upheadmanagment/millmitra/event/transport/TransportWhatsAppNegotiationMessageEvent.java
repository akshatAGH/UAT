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
 * Event representing the negotiation message to be sent via WhatsApp for transport.
 * This event is triggered when a negotiation message is created for sending.
 */
@Getter
public class TransportWhatsAppNegotiationMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final Long sendTo;
    /**
     * The details of the transporter sauda.
     */
    private final TransporterSauda transporterSauda;

    /**
     * Constructs a new TransportWhatsAppNegotiationMessageEvent.
     *
     * @param source           The object on which the event initially occurred (never {@code null}).
     * @param sendTo           The recipient of the WhatsApp message.
     * @param transporterSauda The details of the transporter sauda.
     */
    public TransportWhatsAppNegotiationMessageEvent(Object source, Long sendTo, TransporterSauda transporterSauda) {
        super(source);
        this.sendTo = sendTo;
        this.transporterSauda = transporterSauda;
    }
}