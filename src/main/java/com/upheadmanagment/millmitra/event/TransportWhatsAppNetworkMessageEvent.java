/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.records.TransporterIds;
import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.TransportRequest;
import com.upheadmanagment.millmitra.entity.TransporterSauda;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.List;

@Getter
public class TransportWhatsAppNetworkMessageEvent extends ApplicationEvent {
    private final TransportRequest transportRequest;
    private final TransporterIds transporterIds;

    public TransportWhatsAppNetworkMessageEvent(Object source,
                                                TransportRequest transportRequest, TransporterIds transporterIds) {
        super(source);
        this.transportRequest = transportRequest;
        this.transporterIds = transporterIds;
    }
}