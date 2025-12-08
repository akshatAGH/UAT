/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.transport;

import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.TransporterIds;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransportRequest;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Event representing the transport WhatsApp network message to be sent.
 * This event is triggered when a transport WhatsApp network message is created for sending.
 */
@Getter
public class TransportWhatsAppNetworkMessageEvent extends ApplicationEvent {
    /**
     * The transport request details.
     */
    private final TransportRequest transportRequest;
    /**
     * The IDs of the transporters involved.
     */
    private final TransporterIds transporterIds;

    /**
     * Constructs a new TransportWhatsAppNetworkMessageEvent.
     *
     * @param source           The object on which the event initially occurred (never {@code null}).
     * @param transportRequest The transport request details.
     * @param transporterIds   The IDs of the transporters involved.
     */
    public TransportWhatsAppNetworkMessageEvent(Object source, TransportRequest transportRequest, TransporterIds transporterIds) {
        super(source);
        this.transportRequest = transportRequest;
        this.transporterIds = transporterIds;
    }
}