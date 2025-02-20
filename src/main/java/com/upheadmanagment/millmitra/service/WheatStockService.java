/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.entity.WheatStockEntity;
import com.upheadmanagment.millmitra.repository.WheatStockRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class WheatStockService {

    @Autowired
    private WheatStockRepo wheatStockRepo;

    public BigDecimal getOpeningStock() {
        List<WheatStockEntity> wheatStockEntity = wheatStockRepo.findAllByOrderByCreatedAtDesc();
        if (wheatStockEntity.isEmpty()) {
            return BigDecimal.ZERO;
        } else {
            return wheatStockEntity.get(0).getOpening().add(wheatStockEntity.get(0).getReceived()).subtract(wheatStockEntity.get(0).getConsumed());
        }
    }
}
