/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.TransporterSauda;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public class TransportWhatsAppApproveMessageEvent extends ApplicationEvent {
    private final Long sendTo;
    private final TransporterSauda transporterSauda;

    public TransportWhatsAppApproveMessageEvent(Object source, Long sendTo, TransporterSauda transporterSauda) {
        super(source);
        this.sendTo = sendTo;
        this.transporterSauda = transporterSauda;
    }
}