/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.event;

import com.upheadmanagment.millmitra.dto.BhaavBookDTO;
import com.upheadmanagment.millmitra.entity.BhaavBook;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.List;

@Getter
public class WhatsAppNetworkMessageEvent extends ApplicationEvent {
    private final BhaavBookDTO bhaavBookDTO;
    private final BhaavBook bhaavBook;
    private final List<Long> brokerIds;
    private final List<Long> partyIds;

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