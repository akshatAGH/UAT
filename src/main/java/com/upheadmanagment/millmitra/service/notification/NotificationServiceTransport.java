/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.notification;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.TransporterIds;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransportRequest;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransporterSauda;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.transport.TransportWhatsAppRejectMessageEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationServiceTransport {

    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * sendNetworkMassageSend - Sends a network message.
     * Logic: Publishes a Transport WhatsApp network message event with transport request and transporter IDs.
     *
     * @param transportRequest The TransportRequest entity containing transport details.
     * @param transporterIds   The TransporterIds object containing transporter details.
     */
    @Async
    public void sendNetworkMassageSend(TransportRequest transportRequest, TransporterIds transporterIds) {
        TransportWhatsAppNetworkMessageEvent event = new TransportWhatsAppNetworkMessageEvent(this, transportRequest, transporterIds);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendNegotiationMassageSend - Sends a negotiation message.
     * Logic: Publishes a Transport WhatsApp negotiation message event with transport ID and transporter sauda details.
     *
     * @param transportId      The ID of the transport.
     * @param transporterSauda The TransporterSauda entity containing negotiation details.
     */
    @Async
    public void sendNegotiationMassageSend(Long transportId, TransporterSauda transporterSauda) {
        TransportWhatsAppNegotiationMessageEvent event = new TransportWhatsAppNegotiationMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendApproveMassageSend - Sends an approval message.
     * Logic: Publishes a Transport WhatsApp approval message event with transport ID and transporter sauda details.
     *
     * @param transportId      The ID of the transport.
     * @param transporterSauda The TransporterSauda entity containing approval details.
     */
    @Async
    public void sendApproveMassageSend(Long transportId, TransporterSauda transporterSauda) {
        TransportWhatsAppApproveMessageEvent event = new TransportWhatsAppApproveMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendRejectNotification - Sends a rejection notification.
     * Logic: Publishes a Transport WhatsApp rejection message event with transport ID and transporter sauda details.
     *
     * @param transportId      The ID of the transport.
     * @param transporterSauda The TransporterSauda entity containing rejection details.
     */
    @Async
    public void sendRejectNotification(Long transportId, TransporterSauda transporterSauda) {
        TransportWhatsAppRejectMessageEvent event = new TransportWhatsAppRejectMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    /**
     * sendDirectDispatchNotification - Sends a direct dispatch notification.
     * Logic: Publishes a Transport WhatsApp approval message event if the transport ID is not null.
     *
     * @param transportId      The ID of the transport.
     * @param transporterSauda The TransporterSauda entity containing dispatch details.
     */
    @Async
    public void sendDirectDispatchNotification(Long transportId, TransporterSauda transporterSauda) {
        if (transportId != null) {
            TransportWhatsAppApproveMessageEvent event = new TransportWhatsAppApproveMessageEvent(this, transportId, transporterSauda);
            applicationEventPublisher.publishEvent(event);
        }
    }
}
