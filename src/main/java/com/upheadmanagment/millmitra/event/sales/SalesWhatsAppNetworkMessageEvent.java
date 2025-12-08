/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductBhaavBook;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.List;

/**
 * Event representing a message to be sent via WhatsApp for sale purposes.
 * This event is triggered when a sale message is created for sending.
 */
@Getter
public class SalesWhatsAppNetworkMessageEvent extends ApplicationEvent {
    /**
     * The details of the product Bhaav book.
     */
    private final ProductBhaavBookDTO productBhaavBookDTO;
    /**
     * The Bhaav book details of the product.
     */
    private final ProductBhaavBook productBhaavBook;
    /**
     * The list of broker IDs associated with the sale transaction.
     */
    private final List<Long> brokerIds;
    /**
     * The list of customer IDs associated with the sale transaction.
     */
    private final List<Long> customerIds;

    /**
     * Constructs a new SalesWhatsAppNetworkMessageEvent.
     *
     * @param source              The object on which the event initially occurred (never {@code null}).
     * @param productBhaavBookDTO The details of the product Bhaav book.
     * @param productBhaavBook    The Bhaav book details of the product.
     * @param brokerIds           The list of broker IDs associated with the sale transaction.
     * @param customerIds         The list of customer IDs associated with the sale transaction.
     */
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