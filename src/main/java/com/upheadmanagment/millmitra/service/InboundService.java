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
import com.upheadmanagment.millmitra.entity.InboundDetails;
import com.upheadmanagment.millmitra.entity.Shipment;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.ShipmentRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class InboundService {

    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private ModelMapper modelMapper;

    public InboundingDTO saveProductDetails(InboundingRequestDTO requestDTO) throws EntityNotFoundException, AppException {
        Optional<Shipment> shipment = shipmentRepo.findById(requestDTO.getShipmentId());
        if (shipment.isEmpty()) {
            throw new EntityNotFoundException("Shipment status not found");
        } else {
            InboundDetails inboundDetails = InboundDetails.builder()
                    .ShipmentId(requestDTO.getShipmentId())
                    .gluten(requestDTO.getGluten())
                    .hectoLitre(requestDTO.getHectoLitre())
                    .packageAmount(requestDTO.getPackageAmount())
                    .totalWeight(requestDTO.getTotalWeight())
                    .moisture(requestDTO.getMoisture())
                    .build();

            try {
                inboundDetails = inboundDetailsRepo.save(inboundDetails);
                InboundingDTO inboundingDTO = modelMapper.map(inboundDetails, InboundingDTO.class);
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
