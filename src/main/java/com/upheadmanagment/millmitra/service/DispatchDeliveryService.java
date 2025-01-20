/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DispatchDeliveryService {

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private ProductSaudaService productSaudaService;
    @Autowired
    private DeliveryLogRepo deliveryLogRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private TransportRepo transportRepo;

    @Transactional
    public DispatchDeliveryDTO createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException {
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDeliveryDTO.getProductSaudaResponseId())
                .orElseThrow(() -> new AppException("Invalid Product Sauda Response Id: " + dispatchDeliveryDTO.getProductSaudaResponseId()));

        productSaudaResponse.setOfficerStatus(ProductResponse.PENDING);

        DispatchDelivery dispatchDelivery = DispatchDelivery.builder()
                .productSaudaResponseId(productSaudaResponse.getId())
                .dispatchType(dispatchDeliveryDTO.getDispatchType())
                .status(DispatchStatus.PENDING)
                .deliveryType(dispatchDeliveryDTO.getDeliveryType())
                .loadingCharges(dispatchDeliveryDTO.getLoadingCharges())
                .build();

        dispatchDeliveryRepo.save(dispatchDelivery);
        productSaudaResponseRepo.save(productSaudaResponse);
        return mapFromEntity(dispatchDelivery);
    }

    public DispatchDeliveryDTO updateDispatchDelivery(List<DeliveryLogDTO> deliveryLogDTO, Long dispatchDeliveryId) throws AppException {
        DispatchDelivery dispatchDelivery = dispatchDeliveryRepo.findById(dispatchDeliveryId)
                .orElseThrow(() -> new AppException("Invalid Dispatch Delivery Id: " + dispatchDeliveryId));
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(dispatchDelivery.getProductSaudaResponseId())
                .orElseThrow(() -> new AppException("Invalid Product Sauda Response Id: " + dispatchDelivery.getProductSaudaResponseId()));

        productSaudaResponse.setOfficerStatus(ProductResponse.PENDING);

        for (DeliveryLogDTO logDTO : deliveryLogDTO) {
            Products products = productsRepo.findById(logDTO.getProductId())
                    .orElseThrow(() -> new AppException("Invalid Product Id: " + logDTO.getProductId()));
            Transport transport = transportRepo.findById(logDTO.getTransportId())
                    .orElseThrow(() -> new AppException("Invalid Transport Id: " + logDTO.getTransportId()));
            DeliveryLog deliveryLog = DeliveryLog.builder()
                    .dispatchDeliveryId(dispatchDeliveryId)
                    .productId(products.getId())
                    .transporterId(transport.getId())
                    .inTime(logDTO.getInTime())
                    .outTime(logDTO.getOutTime())
                    .quantity(logDTO.getQuantity())
                    .build();
            deliveryLogRepo.save(deliveryLog);
        }
        productSaudaResponse.setOfficerStatus(ProductResponse.DISPATCHED);
        dispatchDelivery.setStatus(DispatchStatus.DISPATCHED);
        dispatchDeliveryRepo.save(dispatchDelivery);
        productSaudaResponseRepo.save(productSaudaResponse);

        return mapFromEntity(dispatchDelivery);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveries() {
        return dispatchDeliveryRepo.findAll()
                .stream()
                .map(this::mapFromEntity)
                .toList();
    }

    public DispatchDeliveryDTO mapFromEntity(DispatchDelivery dispatchDelivery) {
        ProductSaudaResponseDTO productSaudaResponseDTO = productSaudaResponseRepo.findById(dispatchDelivery.getProductSaudaResponseId())
                .map(productSaudaService::mapFromProductSaudaResponseEntity)
                .orElse(null);

        List<DeliveryLogDTO> deliveryLogDTOs = deliveryLogRepo.findAllByDispatchDeliveryId(dispatchDelivery.getId())
                .stream()
                .map(log -> DeliveryLogDTO.builder()
                        .product(productsRepo.findById(log.getProductId())
                                .map(product -> modelMapper.map(product, Products.class))
                                .orElse(null))
                        .inTime(log.getInTime())
                        .outTime(log.getOutTime())
                        .quantity(log.getQuantity())
                        .transportId(log.getTransporterId())
                        .build())
                .toList();

        DispatchDeliveryDTO dto = modelMapper.map(dispatchDelivery, DispatchDeliveryDTO.class);
        assert productSaudaResponseDTO != null;
        dto.setSenderName(getSenderName(productSaudaResponseDTO));
        dto.setDispatchStatus(dispatchDelivery.getStatus());
        dto.setDeliveryLogDTO(deliveryLogDTOs);

        return dto;
    }

    private String getSenderName(ProductSaudaResponseDTO productSaudaResponseDTO) {
        if (productSaudaResponseDTO.getBroker() != null) {
            return productSaudaResponseDTO.getBroker().getName();
        } else if (productSaudaResponseDTO.getCustomer() != null) {
            return productSaudaResponseDTO.getCustomer().getName();
        }
        return "";
    }

}
