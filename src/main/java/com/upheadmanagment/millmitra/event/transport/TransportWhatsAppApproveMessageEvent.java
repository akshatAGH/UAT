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
 * Event representing the approval of a transport message to be sent via WhatsApp.
 * This event is triggered when a transport message is approved for sending.
 */
@Getter
public class TransportWhatsAppApproveMessageEvent extends ApplicationEvent {
    /**
     * The recipient of the WhatsApp message.
     */
    private final Long sendTo;
    /**
     * The transport Sauda details of the request.
     */
    private final TransporterSauda transporterSauda;

    /**
     * Constructs a new TransportWhatsAppApproveMessageEvent.
     *
     * @param source           The object on which the event initially occurred (never {@code null}).
     * @param sendTo           The recipient of the WhatsApp message.
     * @param transporterSauda The transport Sauda details of the request.
     */
    public TransportWhatsAppApproveMessageEvent(Object source, Long sendTo, TransporterSauda transporterSauda) {
        super(source);
        this.sendTo = sendTo;
        this.transporterSauda = transporterSauda;
    }
}