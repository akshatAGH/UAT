/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.InboundingRequestDTO;
import com.upheadmanagment.millmitra.entity.ProductDetails;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.ProductDetailsRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
public class ProductDetailsService {

    @Autowired
    private ProductDetailsRepo productDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ModelMapper modelMapper;

    public InboundingDTO saveProductDetails(InboundingRequestDTO requestDTO) throws EntityNotFoundException, AppException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException("Shipment status not found");
        } else {
            ProductDetails productDetails = ProductDetails.builder()
                    .ShipmentId(requestDTO.getShipmentId())
                    .gl(requestDTO.getGl())
                    .hl(requestDTO.getHl())
                    .packageAmount(requestDTO.getPackageAmount())
                    .totalWeight(requestDTO.getTotalWeight())
                    .moisture(requestDTO.getMoisture())
                    .build();

            try {
                productDetails = productDetailsRepo.save(productDetails);
                InboundingDTO inboundingDTO = modelMapper.map(productDetails, InboundingDTO.class);
                inboundingDTO.setTruckNumber(shipment.get().getTruckNumber());
                inboundingDTO.setArrivalDate(shipment.get().getArrivalDate());
                inboundingDTO.setTransactionId(shipment.get().getTransactionId());
                inboundingDTO.setDriverName(shipment.get().getDriverName());
                inboundingDTO.setTruckImage(shipment.get().getTruckImage());
                inboundingDTO.setInvoiceImage(shipment.get().getInvoiceImage());
                inboundingDTO.setDriverImage(shipment.get().getDriverImage());
                return inboundingDTO;
            } catch (Exception e) {
                log.error("Error while Onboarding of product details", e);
                throw new AppException("Error while Onboarding of product details");
            }
        }
    }
}
