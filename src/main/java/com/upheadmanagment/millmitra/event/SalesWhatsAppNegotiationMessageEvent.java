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

@Getter
public class SalesWhatsAppNegotiationMessageEvent extends ApplicationEvent {
    private final SuppliersId sendTo;
    private final ProductSaudaResponse productSaudaResponse;
    private final String price;
    private final ProductBhaavBook productBhaavBook;

    public SalesWhatsAppNegotiationMessageEvent(Object source, SuppliersId sendTo, ProductSaudaResponse productSaudaResponse, BigDecimal price, ProductBhaavBook productBhaavBook) {
        super(source);
        this.sendTo = sendTo;
        this.productSaudaResponse = productSaudaResponse;
        this.productBhaavBook = productBhaavBook;
        this.price = BigDecimalFormat.format(price);
    }
}