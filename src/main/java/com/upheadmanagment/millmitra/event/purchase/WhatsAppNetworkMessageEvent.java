/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event.purchase;

import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavBookDTO;
import com.upheadmanagment.millmitra.entity.sauda.purchase.BhaavBook;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.List;

/**
 * Event representing a WhatsApp message to be sent to brokers and parties.
 * This event is triggered when a message is created for sending in purchase flow.
 */
@Getter
public class WhatsAppNetworkMessageEvent extends ApplicationEvent {
    /**
     * The Bhaav book details.
     */
    private final BhaavBookDTO bhaavBookDTO;
    /**
     * The Bhaav book entity.
     */
    private final BhaavBook bhaavBook;
    /**
     * The list of broker IDs to whom the message is sent.
     */
    private final List<Long> brokerIds;
    /**
     * The list of party IDs to whom the message is sent.
     */
    private final List<Long> partyIds;

    /**
     * Constructs a new WhatsAppNetworkMessageEvent.
     *
     * @param source       The object on which the event initially occurred (never {@code null}).
     * @param bhaavBookDTO The Bhaav book details.
     * @param bhaavBook    The Bhaav book entity.
     * @param brokerIds    The list of broker IDs to whom the message is sent.
     * @param partyIds     The list of party IDs to whom the message is sent.
     */
    public WhatsAppNetworkMessageEvent(Object source,
                                       BhaavBookDTO bhaavBookDTO,
                                       BhaavBook bhaavBook,
                                       List<Long> brokerIds,
                                       List<Long> partyIds) {
        super(source);
        this.bhaavBookDTO = bhaavBookDTO;
        this.bhaavBook = bhaavBook;
        this.brokerIds = brokerIds;
        this.partyIds = partyIds;
    }
}