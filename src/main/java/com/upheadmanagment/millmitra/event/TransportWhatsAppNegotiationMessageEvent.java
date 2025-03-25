/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.records.SuppliersId;
import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.TransporterSauda;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;

@Getter
public class TransportWhatsAppNegotiationMessageEvent extends ApplicationEvent {
    private final Long sendTo;
    private final TransporterSauda productSaudaResponse;

    public TransportWhatsAppNegotiationMessageEvent(Object source, Long sendTo, TransporterSauda productSaudaResponse) {
        super(source);
        this.sendTo = sendTo;
        this.productSaudaResponse = productSaudaResponse;
    }
}