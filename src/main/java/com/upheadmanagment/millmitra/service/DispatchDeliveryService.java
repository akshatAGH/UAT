/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.DispatchProductsRecordDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.DeliveryType;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DispatchDeliveryService {

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private DispatchDeliveryRepo dispatchDeliveryRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private DeliveryLogRepo deliveryLogRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private DispatchProductsRecordRepo dispatchProductsRecordRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;

    @Transactional
    public DispatchDeliveryDTO createDispatchDelivery(DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException {
        ProductSaudaResponse productSaudaResponse = null;
        if (dispatchDeliveryDTO.getProductSaudaResponseId() != null) {
            productSaudaResponse = productSaudaResponseRepo.findById(dispatchDeliveryDTO.getProductSaudaResponseId())
                    .orElseThrow(() -> new AppException("Invalid Product Sauda Response Id: " + dispatchDeliveryDTO.getProductSaudaResponseId()));

            productSaudaResponse.setOfficerStatus(ProductResponse.SCHEDULED);
            productSaudaResponseRepo.save(productSaudaResponse);
        }


        DispatchDelivery dispatchDelivery = DispatchDelivery.builder()
                .productSaudaResponseId(productSaudaResponse == null ? null : productSaudaResponse.getId())
                .dispatchType(dispatchDeliveryDTO.getDispatchType())
                .status(DispatchStatus.DISPATCHED)
                .deliveryType(dispatchDeliveryDTO.getDeliveryType() == null ? DeliveryType.EX_MILL : dispatchDeliveryDTO.getDeliveryType())
                .loadingCharges(dispatchDeliveryDTO.getLoadingCharges())
                .senderName(dispatchDeliveryDTO.getSenderName())
                .brokerId(dispatchDeliveryDTO.getBrokerId())
                .customerId(dispatchDeliveryDTO.getCustomerId())
                .build();

        List<DispatchProductsRecord> dispatchProductsRecords = new ArrayList<>();

        List<Long> productIds = dispatchDeliveryDTO.getDeliveryLog().stream()
                .flatMap(log -> log.getDispatchProducts().stream().map(DispatchProductsRecordDTO::getProductId))
                .toList();
        Map<Long, Products> productsMap = productsRepo.findAllById(productIds).stream()
                .collect(Collectors.toMap(Products::getId, product -> product));

        for (DeliveryLogDTO deliveryLogDTO : dispatchDeliveryDTO.getDeliveryLog()) {
            for (DispatchProductsRecordDTO dispatchProductsRecordDTO : deliveryLogDTO.getDispatchProducts()) {
                if (dispatchProductsRecordDTO.isPartialDispatch()) {
                    if (dispatchProductsRecords.stream().anyMatch(record -> record.getProductId().equals(dispatchProductsRecordDTO.getProductId()))) {
                        throw new AppException("Product Id: " + dispatchProductsRecordDTO.getProductId() + " already added");
                    }
                }
            }
            DeliveryLog deliveryLog = DeliveryLog.builder()
                    .dispatchDeliveryId(dispatchDelivery.getId())
                    .truckName(deliveryLogDTO.getTruckName())
                    .inTime(deliveryLogDTO.getInTime())
                    .outTime(deliveryLogDTO.getOutTime())
                    .build();
            deliveryLog = deliveryLogRepo.save(deliveryLog);
            for (DispatchProductsRecordDTO dispatchProductsRecordDTO : deliveryLogDTO.getDispatchProducts()) {
                if (dispatchProductsRecordDTO.isPartialDispatch()) {
                    dispatchDelivery.setStatus(DispatchStatus.PENDING);
                }
                Products product = productsMap.get(dispatchProductsRecordDTO.getProductId());
                if (product == null) {
                    throw new AppException("Invalid Product Id: " + dispatchProductsRecordDTO.getProductId());
                }
                DispatchProductsRecord dispatchProductsRecord = DispatchProductsRecord.builder()
                        .productId(product.getId())
                        .deliveryLogId(deliveryLog.getId())
                        .quantity(dispatchProductsRecordDTO.getQuantity())
                        .build();
                dispatchProductsRecords.add(dispatchProductsRecord);
            }
        }

        dispatchDeliveryRepo.save(dispatchDelivery);

        dispatchProductsRecordRepo.saveAll(dispatchProductsRecords);

        return mapFromEntity(dispatchDelivery);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveries() {
        return dispatchDeliveryRepo.findAll()
                .stream()
                .map(this::mapFromEntity)
                .toList();
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesFilteredMIll() throws AppException, InvalidArgumentException {
        List<Long> millIds = userMillRepo.findAllByUserIdAndDeletedFalse(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList();
        List<Long> userIds = userMillRepo.findAllByMillIdInAndDeletedFalse(millIds).stream().map(UserMill::getUserId).toList();

        return dispatchDeliveryRepo.findAllByCreatedByIn(userIds)
                .stream()
                .map(this::mapFromEntity)
                .toList();

    }

    public DispatchDeliveryDTO getDispatchDeliveryById(Long id) {
        return dispatchDeliveryRepo.findById(id)
                .map(this::mapFromEntity)
                .orElse(null);
    }

    public List<DispatchDeliveryDTO> getAllDispatchDeliveriesByDate(LocalDateTime date) {
        LocalDate today;
        if (date == null) {
            today = LocalDate.now();
        } else {
            today = date.toLocalDate();
        }
        return dispatchDeliveryRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                        today.atStartOfDay(), today.atTime(23, 59, 59)
                )
                .stream()
                .map(this::mapFromEntity)
                .toList();
    }

    public DispatchDeliveryDTO mapFromEntity(DispatchDelivery dispatchDelivery) {
        List<DeliveryLog> deliveryLog = deliveryLogRepo.findAllByDispatchDeliveryId(dispatchDelivery.getId());
        List<DispatchProductsRecord> dispatchProductsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdIn(
                deliveryLog.stream().map(DeliveryLog::getId).toList()
        );

        DispatchDeliveryDTO dto = modelMapper.map(dispatchDelivery, DispatchDeliveryDTO.class);
        dto.setDeliveryLog(
                deliveryLog.stream()
                        .map(log -> {
                            DeliveryLogDTO logDTO = modelMapper.map(log, DeliveryLogDTO.class);
                            logDTO.setDispatchProducts(
                                    dispatchProductsRecords.stream()
                                            .filter(record -> record.getDeliveryLogId().equals(log.getId()))
                                            .map(
                                                    record -> DispatchProductsRecordDTO.builder()
                                                            .productId(record.getProductId())
                                                            .productName(productsRepo.findById(record.getProductId()).isPresent() ? LanguageDetect.getFieldValue(
                                                                    modelMapper.map(productsRepo.findById(record.getProductId()).get(), Products.class),
                                                                    "productName"
                                                            ) : null)
                                                            .quantity(record.getQuantity())
                                                            .build()
                                            )
                                            .toList()
                            );
                            return logDTO;
                        })
                        .toList()
        );

        return dto;
    }

}
