/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.List;

@Getter
public class SalesWhatsAppNetworkMessageEvent extends ApplicationEvent {
    private final ProductBhaavBookDTO productBhaavBookDTO;
    private final ProductBhaavBook productBhaavBook;
    private final List<Long> brokerIds;
    private final List<Long> customerIds;

    public SalesWhatsAppNetworkMessageEvent(Object source,
                                            ProductBhaavBookDTO productBhaavBookDTO,
                                            ProductBhaavBook productBhaavBook,
                                            List<Long> brokerIds,
                                            List<Long> customerIds) {
        super(source);
        this.productBhaavBookDTO = productBhaavBookDTO;
        this.productBhaavBook = productBhaavBook;
        this.brokerIds = brokerIds;
        this.customerIds = customerIds;
    }
}