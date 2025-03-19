/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.records.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.entity.BhaavResponse;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public class SalesWhatsAppApproveMessageEvent extends ApplicationEvent {
    private final PurchaseSuppliersId sendTo;
    private final BhaavResponse bhaavResponse;
    private final SaudaBook saudaBook;
    private final int truckNumber;
    private final String price;
    private final String DeliveryDate;

    public SalesWhatsAppApproveMessageEvent(Object source, PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse, SaudaBook saudaBook, int truckNumber, BigDecimal price, LocalDateTime DeliveryDate) {
        super(source);
        this.sendTo = sendTo;
        this.bhaavResponse = bhaavResponse;
        this.saudaBook = saudaBook;
        this.truckNumber = truckNumber;
        this.price = BigDecimalFormat.format(price);
        this.DeliveryDate = DeliveryDate.toLocalDate().toString();
    }
}