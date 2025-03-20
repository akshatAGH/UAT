/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.records.SuppliersId;
import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public class SalesWhatsAppApproveMessageEvent extends ApplicationEvent {
    private final SuppliersId sendTo;
    private final ProductSaudaResponse productSaudaResponse;
    private final ProductBhaavBook productBhaavBook;
    private final int truckNumber;
    private final String price;
    private final String DeliveryDate;

    public SalesWhatsAppApproveMessageEvent(Object source, SuppliersId sendTo, ProductSaudaResponse productSaudaResponse, ProductBhaavBook productBhaavBook, int truckNumber, BigDecimal price, LocalDateTime DeliveryDate) {
        super(source);
        this.sendTo = sendTo;
        this.productSaudaResponse = productSaudaResponse;
        this.productBhaavBook = productBhaavBook;
        this.truckNumber = truckNumber;
        this.price = BigDecimalFormat.format(price);
        this.DeliveryDate = DeliveryDate.toLocalDate().toString();
    }
}