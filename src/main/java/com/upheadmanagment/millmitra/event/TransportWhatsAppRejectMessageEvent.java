/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.records.SuppliersId;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.TransporterSauda;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class TransportWhatsAppRejectMessageEvent extends ApplicationEvent {
    private final Long sendTo;
    private final TransporterSauda transporterSauda;

    public TransportWhatsAppRejectMessageEvent(Object source, Long sendTo, TransporterSauda productSaudaResponse) {
        super(source);
        this.sendTo = sendTo;
        this.transporterSauda = productSaudaResponse;
    }
}
