/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.entity.DeliveryLog;
import com.upheadmanagment.millmitra.entity.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.enums.TransportStatusEnum;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.DeliveryLogRepo;
import com.upheadmanagment.millmitra.repository.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.ProductSaudaResponseRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
public class DeliveryLogService {

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private DeliveryLogRepo deliveryLogRepo;
    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;

    private DispatchDeliveryService dispatchDeliveryService;

    public DeliveryLogDTO createTransportationLog(DeliveryLogDTO deliveryLogDTO) {
        DeliveryLog deliveryLog = modelMapper.map(deliveryLogDTO, DeliveryLog.class);
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(deliveryLog
                .getDispatchDeliveryId()).orElseThrow(() -> new RuntimeException("Dispatch Delivery not found"));
        dispatchDelivery.setStatus(DispatchStatus.SCHEDULED);
        dispatchDeliveryRepo.save(dispatchDelivery);
        return this.mapFromEntity(deliveryLogRepo.save(deliveryLog));
    }

    public DispatchDeliveryDTO updateDeliveryLog(Long dispatchDeliveryId, TransportStatusEnum transportStatus) throws AppException {
        List<DeliveryLog> deliveryLogs = deliveryLogRepo.findAllByDispatchDeliveryId(dispatchDeliveryId);
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(dispatchDeliveryId).orElseThrow(() -> new RuntimeException("Dispatch Delivery not found"));
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDelivery.getProductSaudaResponseId()).orElseThrow(() -> new RuntimeException("Product Sauda Response not found"));
        BigDecimal totalQuantity = deliveryLogs.stream().map(DeliveryLog::getDeliveryQuantityPerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add);

        if (transportStatus.equals(TransportStatusEnum.COMPLETED)) {
            if (productSaudaResponse.getQuantityPerQuintal().compareTo(totalQuantity) == 0) {
                dispatchDelivery.setStatus(DispatchStatus.DISPATCHED);
                productSaudaResponse.setOfficerStatus(ProductResponse.DISPATCHED);
                productSaudaResponseRepo.save(productSaudaResponse);
            } else {
                throw new AppException("Quantity mismatch");
            }
        } else {
            if (productSaudaResponse.getQuantityPerQuintal().compareTo(totalQuantity) == 0) {
                productSaudaResponse.setOfficerStatus(ProductResponse.DISPATCHED);
                dispatchDelivery.setStatus(DispatchStatus.DISPATCHED);
                productSaudaResponseRepo.save(productSaudaResponse);
            } else {
                dispatchDelivery.setStatus(DispatchStatus.PENDING);
            }
        }
        deliveryLogRepo.saveAll(deliveryLogs);
        dispatchDeliveryRepo.save(dispatchDelivery);

        return dispatchDeliveryService.mapFromEntity(dispatchDelivery);
    }

    public DeliveryLogDTO mapFromEntity(DeliveryLog deliveryLog) {
        return modelMapper.map(deliveryLog, DeliveryLogDTO.class);
    }
}

