/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.MinimalDispatchDeliveryDTO;
import com.upheadmanagment.millmitra.entity.DispatchDelivery;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class DispatchService {

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;

    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;

    @Autowired
    private BrokerRepo brokerRepo;

    @Autowired
    private CustomerRepo customerRepo;

    @Autowired
    private ProductsRepo productsRepo;


    public void createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) {
        modelMapper.map(dispatchDeliveryRepo.save(modelMapper.map(dispatchDeliveryDTO, DispatchDelivery.class)), DispatchDeliveryDTO.class);
    }

    public List<MinimalDispatchDeliveryDTO> getAllDispatchDeliveries() {
        LocalDate today = LocalDate.now();

        List<DispatchDelivery> dispatchDeliveries = dispatchDeliveryRepo.findAllByCreatedAtBetween(
                today.atStartOfDay(),
                today.atTime(23, 59, 59)
        );

        return dispatchDeliveries.stream()
                .map(dispatch -> {
                    DispatchDeliveryDTO dto = modelMapper.map(dispatch, DispatchDeliveryDTO.class);
                    productSaudaResponseRepo.findById(dispatch.getProductSaudaResponseId()).ifPresent(productSaudaResponse -> {
                        customerRepo.findById(productSaudaResponse.getCustomerId()).ifPresent(customer -> {
                            dto.setCustomerName(LanguageDetect.getFieldValue(customer, "name"));
                        });
                        brokerRepo.findById(productSaudaResponse.getBrokerId()).ifPresent(broker -> {
                            dto.setBrokerName(LanguageDetect.getFieldValue(broker, "name"));
                        });
                    });

                    return MinimalDispatchDeliveryDTO.builder()
                            .dispatchDate(dto.getDispatchDate())
                            .status(dto.getStatus())
                            .customerName(dto.getCustomerName())
                            .brokerName(dto.getBrokerName())
                            .build();
                })
                .filter(dto -> dto.getCustomerName() != null && dto.getBrokerName() != null)
                .toList();
    }

    public DispatchDeliveryDTO getDispatchDeliveryById(Long id) {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(id).orElseThrow(
                () -> new RuntimeException("Dispatch Supervisor not found with id: " + id));

        DispatchDeliveryDTO dto = modelMapper.map(dispatchDelivery, DispatchDeliveryDTO.class);

        productSaudaResponseRepo.findById(dispatchDelivery.getProductSaudaResponseId()).ifPresent(productSaudaResponse -> {
            String productName = productsRepo.findById(productSaudaResponse.getProductId())
                    .map(product -> LanguageDetect.getFieldValue(product, "productName"))
                    .orElse("Product Name Not Found");

            dto.setProductName(productName);
        });

        return dto;
    }

    public void updateDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO, Long id) {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(id).orElseThrow(
                () -> new RuntimeException("Dispatch Supervisor not found with id: " + id));

        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getTransporterId(), dispatchDelivery::setTransporterId);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getFreightAmount(), dispatchDelivery::setFreightAmount);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getVehicleNumber(), dispatchDelivery::setVehicleNumber);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getQuantityPerBag(), dispatchDelivery::setQuantityPerBag);
        PartialUpdateUtil.updateIfNotNull(dispatchDeliveryDTO.getQuantityPerUnit(), dispatchDelivery::setQuantityPerUnit);

        dispatchDeliveryRepo.save(dispatchDelivery);
    }

    public void changeStatusDispatchDelivery(Long Id, DispatchStatus status) {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(Id).orElseThrow(
                () -> new RuntimeException("Dispatch Supervisor not found with id: " + Id));

        dispatchDelivery.setStatus(status);

        dispatchDeliveryRepo.save(dispatchDelivery);
    }


}
