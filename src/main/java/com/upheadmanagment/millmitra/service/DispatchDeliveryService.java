/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.entity.DispatchDelivery;
import com.upheadmanagment.millmitra.repository.DeliveryLogRepo;
import com.upheadmanagment.millmitra.repository.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.ProductSaudaResponseRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DispatchDeliveryService {

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private ProductBhaavBookService productBhaavBookService;
    @Autowired
    private DeliveryLogRepo deliveryLogRepo;

    @Async
    @Transactional
    public void createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) {
        modelMapper.map(dispatchDeliveryRepo.save(modelMapper.map(dispatchDeliveryDTO, DispatchDelivery.class)), DispatchDeliveryDTO.class);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveries(LocalDateTime requestDate) {
        LocalDateTime startDate = requestDate.toLocalDate().atStartOfDay();
        LocalDateTime endDate = requestDate.plusDays(1);

        List<DispatchDelivery> dispatchDeliveries = dispatchDeliveryRepo.findAllByCreatedAtBetween(startDate, endDate);

        return dispatchDeliveries.stream()
                .map(this::mapFromEntity)
                .collect(Collectors.toList());
    }

    public DispatchDeliveryDTO mapFromEntity(DispatchDelivery dispatchDelivery) {
        DispatchDeliveryDTO dispatchDeliveryDTO = modelMapper.map(dispatchDelivery, DispatchDeliveryDTO.class);

        dispatchDeliveryDTO.setProductSaudaResponse(
                productSaudaResponseRepo.findById(dispatchDelivery.getProductSaudaResponseId())
                        .map(productBhaavBookService::mapFromProductSaudaResponseEntity)
                        .orElse(null)
        );
        dispatchDeliveryDTO.setDeliveryLog(
                deliveryLogRepo.findAllByDispatchDeliveryId(dispatchDelivery.getId())
                        .stream()
                        .map(deliveryLog -> modelMapper.map(deliveryLog, DeliveryLogDTO.class))
                        .collect(Collectors.toList())
        );
        return dispatchDeliveryDTO;
    }

}
