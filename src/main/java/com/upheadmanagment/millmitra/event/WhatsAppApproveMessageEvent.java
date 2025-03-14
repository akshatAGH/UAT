/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.records.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.entity.BhaavResponse;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class WhatsAppApproveMessageEvent extends ApplicationEvent {
    private final PurchaseSuppliersId sendTo;
    private final BhaavResponse bhaavResponse;
    private final SaudaBook saudaBook;

    public WhatsAppApproveMessageEvent(Object source, PurchaseSuppliersId sendTo, BhaavResponse bhaavResponse, SaudaBook saudaBook) {
        super(source);
        this.sendTo = sendTo;
        this.bhaavResponse = bhaavResponse;
        this.saudaBook = saudaBook;
    }
}