/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.records.TransporterIds;
import com.upheadmanagment.millmitra.entity.TransportRequest;
import com.upheadmanagment.millmitra.entity.TransporterSauda;
import com.upheadmanagment.millmitra.event.TransportWhatsAppApproveMessageEvent;
import com.upheadmanagment.millmitra.event.TransportWhatsAppNegotiationMessageEvent;
import com.upheadmanagment.millmitra.event.TransportWhatsAppNetworkMessageEvent;
import com.upheadmanagment.millmitra.event.TransportWhatsAppRejectMessageEvent;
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

    @Async
    public void sendNetworkMassageSend(TransportRequest transportRequest, TransporterIds transporterIds) {
        TransportWhatsAppNetworkMessageEvent event = new TransportWhatsAppNetworkMessageEvent(this, transportRequest, transporterIds);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendNegotiationMassageSend(Long transportId, TransporterSauda transporterSauda) {
        TransportWhatsAppNegotiationMessageEvent event = new TransportWhatsAppNegotiationMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendApproveMassageSend(Long transportId, TransporterSauda transporterSauda) {
        TransportWhatsAppApproveMessageEvent event = new TransportWhatsAppApproveMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendRejectNotification(Long transportId, TransporterSauda transporterSauda) {
        TransportWhatsAppRejectMessageEvent event = new TransportWhatsAppRejectMessageEvent(this, transportId, transporterSauda);
        applicationEventPublisher.publishEvent(event);
    }

    @Async
    public void sendDirectDispatchNotification(Long transportId, TransporterSauda transporterSauda) {
        if (transportId != null) {
            TransportWhatsAppApproveMessageEvent event = new TransportWhatsAppApproveMessageEvent(this, transportId, transporterSauda);
            applicationEventPublisher.publishEvent(event);
        }
    }
}
